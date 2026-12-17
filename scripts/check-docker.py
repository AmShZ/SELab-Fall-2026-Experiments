import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
import json
from math import ceil
from time import perf_counter, sleep
from urllib.error import HTTPError
from urllib.request import Request, urlopen


def request(port, path, *, method="GET", user=None, body=None, headers=None):
    headers = dict(headers or {})
    if user is not None:
        headers["X-Demo-User-Id"] = str(user)
    if body is not None:
        headers["Content-Type"] = "application/json"
        body = json.dumps(body).encode()
    query = Request(f"http://127.0.0.1:{port}{path}", data=body, headers=headers, method=method)
    started = perf_counter()
    try:
        response = urlopen(query, timeout=12)
    except HTTPError as error:
        response = error
    with response:
        return response.status, response.headers, response.read(), perf_counter() - started


def api(port, path, *, method="GET", user=None, body=None):
    status, _, payload, _ = request(port, f"/api{path}", method=method, user=user, body=body)
    if not 200 <= status < 300:
        raise RuntimeError(f"{method} {path}: HTTP {status}, {payload.decode()}")
    return json.loads(payload) if payload else None


def scenario(port, code):
    users = api(port, "/users")
    instructor = next(user["id"] for user in users if user["role"] == "INSTRUCTOR")
    student = next(user["id"] for user in users if user["role"] == "STUDENT")
    course = api(port, "/courses", user=instructor, method="POST",
                 body={"code": code, "title": f"Lab 5 verification {code}"})
    course_id = course["id"]
    api(port, f"/courses/{course_id}/publish", user=instructor, method="POST")
    due = (datetime.now(timezone.utc) + timedelta(days=1)).isoformat()
    assignment = api(port, f"/courses/{course_id}/assignments", user=instructor, method="POST",
                     body={"title": "Container verification", "description": "Lab 5 test data", "dueAt": due})
    assignment_id = assignment["id"]
    api(port, f"/assignments/{assignment_id}/publish", user=instructor, method="POST")
    api(port, f"/courses/{course_id}/enrollments", user=student, method="POST")
    submissions_path = f"/assignments/{assignment_id}/submissions"
    answer = api(port, submissions_path, user=student, method="POST",
                 body={"content": "Docker lab verification"})
    assert any(item["id"] == answer["id"] for item in api(port, submissions_path, user=instructor))
    api(port, f"/submissions/{answer['id']}/grade", user=instructor, method="PATCH",
        body={"grade": 18, "feedback": "Verification passed"})
    student_rows = api(port, "/me/submissions", user=student)
    grade = next(item for item in student_rows if item["id"] == answer["id"])
    assert grade["grade"] == 18
    reports = api(port, "/reports/overview", user=instructor)
    assert any(row["courseId"] == course_id for row in reports)
    return {"course": code, "courseId": course_id, "assignmentId": assignment_id,
            "submissionId": answer["id"], "studentGrade": grade["grade"],
            "feedback": grade["feedback"], "reportVisible": True}


def course_present(port, code):
    users = api(port, "/users")
    student = next(user["id"] for user in users if user["role"] == "STUDENT")
    courses = api(port, "/courses", user=student)
    return {"course": code, "present": any(course["code"] == code for course in courses)}


def check_headers(port):
    readings = {}
    for path in ("/", "/assets/styles.css", "/api/users", "/actuator/health"):
        status, headers, _, _ = request(port, path, headers={"Accept-Encoding": "gzip"})
        expected = 404 if path.startswith("/actuator") else 200
        assert status == expected, (path, status)
        assert headers.get("X-Content-Type-Options") == "nosniff", path
        assert headers.get("X-Frame-Options") == "DENY", path
        readings[path] = {"status": status, **{
            name: headers.get(name) for name in (
                "Content-Encoding", "Cache-Control", "X-Content-Type-Options", "X-Frame-Options")
        }}
    return readings


def instance_request(port, delay=0):
    code, headers, _, duration = request(port, f"/api/whoami?delayMs={delay}")
    return code, headers.get("X-Backend-Instance"), duration


def counts(rows):
    return Counter(code for code, _, _ in rows)


def check_rate_limit(port):
    with ThreadPoolExecutor(max_workers=36) as pool:
        rows = list(pool.map(lambda _: instance_request(port, 300), range(48)))
    statuses = counts(rows)
    assert statuses[200] > 0 and statuses[429] > 0, statuses
    assert set(statuses) <= {200, 429}, statuses
    return {"requests": len(rows), "statuses": statuses}


def spread(port):
    rows = []
    for _ in range(18):
        rows.append(instance_request(port))
        sleep(0.13)
    return {"requests": len(rows), "statuses": counts(rows),
            "instances": Counter(instance for code, instance, _ in rows if code == 200)}


def mixed(port):
    requests = [900 if i % 7 in (0, 1, 3) else 0 for i in range(42)]
    with ThreadPoolExecutor(max_workers=16) as pool:
        tasks = []
        started = perf_counter()
        for i, delay in enumerate(requests):
            sleep(max(0, started + 0.125 * i - perf_counter()))
            tasks.append(pool.submit(instance_request, port, delay))
        rows = [task.result() for task in tasks]

    durations = sorted(duration for code, _, duration in rows if code == 200)
    assert durations, counts(rows)
    return {
        "statuses": counts(rows),
        "slow_per_instance": Counter(instance for delay, (code, instance, _) in zip(requests, rows)
                                     if delay and code == 200),
        "fast_per_instance": Counter(instance for delay, (code, instance, _) in zip(requests, rows)
                                     if not delay and code == 200),
        "p95_ms": round(durations[ceil(0.95 * len(durations)) - 1] * 1000, 1),
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Exercise the local SELab demo.")
    parser.add_argument("check", choices=["scenario", "present", "headers", "rate", "spread", "mixed"])
    parser.add_argument("--port", type=int, default=8080)
    parser.add_argument("--code", default="DOCKER5")
    args = parser.parse_args()
    if args.check == "scenario":
        result = scenario(args.port, args.code)
    elif args.check == "present":
        result = course_present(args.port, args.code)
    else:
        methods = {"headers": check_headers, "rate": check_rate_limit, "spread": spread, "mixed": mixed}
        result = methods[args.check](args.port)
    print(json.dumps(result, indent=2))
