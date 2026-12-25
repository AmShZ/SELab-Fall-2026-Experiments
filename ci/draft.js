if (course.code.startsWith('E2E-') && course.status === 'DRAFT' && user.role === 'INSTRUCTOR') {
    const input = el('input', { name: 'newTitle', value: course.title });
    const save = el('button', { type: 'button', text: 'ذخیره' });
    const remove = el('button', { type: 'button', text: 'حذف' });
    const change = async method => {
      const result = await fetch('/api/test/drafts/' + course.id, {
        method,
        headers: { 'X-Demo-User-Id': user.id, 'Content-Type': 'application/json' },
        body: method === 'PATCH' ? JSON.stringify({ title: input.value }) : undefined
      });
      if (!result.ok) throw Error('Draft request failed');
      await refresh();
    };
    save.onclick = () => change('PATCH');
    remove.onclick = () => change('DELETE');
    actions.append(input, save, remove);
  }
