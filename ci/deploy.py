"""Release a SHA on an isolated runner. The database lives across replacements."""
import csv
import json
import os
from pathlib import Path
import secrets
import subprocess
import threading
import time
import urllib.request
import urllib.error

base = 'http://127.0.0.1:8080'
env = os.environ
env.update(IMAGE_ROOT=env['GITHUB_REPOSITORY'].lower(), POSTGRES_USER='selab',
           POSTGRES_DB='selab', POSTGRES_PASSWORD=secrets.token_hex(20))
print('::add-mask::'+env['POSTGRES_PASSWORD'])
state = Path('last-good.json')
course = None


def note(label, text):
    print(f'::notice title={label}::{text}')


def compose(*args):
    return subprocess.check_output(['docker','compose','-f','docker-compose.prod.yml',*args],
                                   text=True, timeout=240).strip()


def check_instances():
    end = time.monotonic()+180
    while time.monotonic()<end:
        ids = compose('ps','-a','-q','backend').splitlines()
        status = [subprocess.check_output(['docker','inspect','--format',
                  '{{.State.Status}}/{{.State.Health.Status}}',i],text=True).strip() for i in ids]
        print('Backend readiness:',status)
        if status == ['running/healthy']*3:
            return
        if any(s.startswith('exited') for s in status):
            raise RuntimeError('A backend exited before readiness')
        time.sleep(3)
    raise TimeoutError('Three healthy instances required in 180 seconds')


def request(path, payload=None):
    body = json.dumps(payload).encode() if payload else None
    r = urllib.request.Request(base+path, data=body,
        headers={'Content-Type':'application/json','X-Demo-User-Id':'1'})
    with urllib.request.urlopen(r, timeout=3) as resp:
        if resp.status != 200:
            raise RuntimeError(str(resp.status))
        return json.load(resp)


def smoke(tag):
    global course
    seen = set()
    for _ in range(48):
        try:
            result = request('/api/whoami?delayMs=2')
        except OSError:
            time.sleep(1)
            continue
        if result.get('version') != tag:
            raise RuntimeError('Unexpected revision '+str(result))
        seen.add(result['instance'])
        if len(seen) == 3:
            break
        time.sleep(.34)
    if len(seen)!=3:
        raise RuntimeError('Did not reach all replicas')
    note('HTTP 200',f'{tag} instances={sorted(seen)}')
    with urllib.request.urlopen(base+'/', timeout=3) as res:
        assert b'dir="rtl"' in res.read()
    if course is None:
        code = 'CI-'+secrets.token_hex(3).upper()
        course = request('/api/courses', {'code':code,'title':'Release check'})
        assert course['code']==code and course['title']=='Release check'
    saved = request('/api/courses/'+str(course['id']))
    assert all(saved[k]==course[k] for k in ('id','code','title'))
    note('Read through Nginx',f"{saved['id']} {saved['code']} {saved['title']}")


def release(tag, bad=False):
    return dict(BACK_TAG=tag, WEB_TAG=tag, DB_HOST='missing.invalid' if bad else 'db')


def activate(config, replace):
    env.update(config)
    if replace:
        compose('stop','backend')
    compose('up','-d','--scale','backend=3','--no-build','backend')
    check_instances()
    compose('up','-d','--no-deps','--no-build','nginx')
    if replace:
        compose('exec','-T','nginx','nginx','-s','reload')
    smoke(config['BACK_TAG'])
    temp = state.with_suffix('.tmp')
    temp.write_text(json.dumps(config))
    temp.replace(state)
    note('Healthy',config['BACK_TAG'])


def measure(stop, rows):
    t = time.monotonic()
    while not stop.is_set():
        now = time.monotonic()
        try:
            with urllib.request.urlopen(base+'/api/whoami',timeout=.4) as res:
                status = str(res.status)
                version = json.load(res)['version']
        except urllib.error.HTTPError as e:
            status,version = str(e.code),''
        except (OSError, ValueError, KeyError) as e:
            status,version = type(e).__name__,''
        rows.append((now,status,round(1000*(time.monotonic()-now),2),version))
        t += .5
        stop.wait(max(0,t-time.monotonic()))


def update(config):
    prev = json.loads(state.read_text()) if state.exists() else None
    rows,stop = [],threading.Event()
    if prev:
        note('Snapshot',str(prev))
        thread = threading.Thread(target=measure,args=(stop,rows))
        thread.start()
        time.sleep(1.5)
    start = time.monotonic()
    try:
        activate(config, bool(prev))
    except Exception as exc:
        note('Deployment failure',str(exc))
        if prev:
            activate(prev, True)
            note('Rollback verified',prev['BACK_TAG'])
        else:
            note('No rollback','No healthy version yet')
        raise
    finally:
        total = time.monotonic()-start
        if prev:
            time.sleep(1.5)
            stop.set()
            thread.join()
            with open('requests.csv','w',newline='') as f:
                writer = csv.writer(f)
                writer.writerow(['seconds_from_start','status','duration_ms','version'])
                writer.writerows((round(t-start,4),s,d,v) for t,s,d,v in rows)
            lost = [t for t,s,_,_ in rows if s!='200']
            gap = 0
            if lost:
                restored = next((t for t,s,_,_ in rows if t>lost[-1] and s=='200'),None)
                gap = round(restored-lost[0],3) if restored else 'unresolved'
            note('Availability',f'2 Hz timeout=400ms n={len(rows)} failed={len(lost)} '
                 f'failure_pct={100*len(lost)/len(rows):.2f} downtime_s={gap} elapsed_s={total:.2f}')


if __name__=='__main__':
    if env.get('BASE_SHA'):
        first = release(env['BASE_SHA'])
        env.update(first)
        compose('pull')
        update(first)
    target = release(env['GITHUB_SHA'],env.get('FAULT')=='yes')
    env.update(target)
    compose('pull','nginx','backend')
    update(target)
