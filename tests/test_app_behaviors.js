'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const { JSDOM, VirtualConsole } = require('jsdom');

const FIXED_NOW_PARTS = [2026, 7, 28, 12, 30, 0, 0];
const htmlPath = 'app/src/main/assets/index.html';
const bridgePath = 'app/src/main/assets/capacitor-bridge.js';

function plannerData(overrides = {}) {
  return JSON.stringify({
    entries: {}, untimed: {}, backlog: [], recurring: [], recurEx: {}, notes: {}, ...overrides
  });
}

// 3.3.4: the phone copy stores runs of equal 5-minute slots ("ep"); this expands it like the app does
function storedData(raw) {
  const d = JSON.parse(raw);
  if (!d.entries && Array.isArray(d.ep)) {
    d.entries = {};
    for (const [first, n, v] of d.ep) {
      let [y, mo, da, h, m] = first.split('-');
      h = +h; m = +m;
      for (let i = 0; i < n; i++) {
        d.entries[`${y}-${mo}-${da}-${h}-${m}`] = v;
        m += 5; if (m >= 60) { m -= 60; h++; }
      }
    }
  }
  return d;
}

function delay(ms = 30) {
  return new Promise(resolve => setTimeout(resolve, ms));
}

async function openApp(storage = {}, native = false) {
  const bridge = fs.readFileSync(bridgePath, 'utf8');
  const html = fs.readFileSync(htmlPath, 'utf8').replace(
    '<script src="./capacitor-bridge.js"></script>',
    `<script>${bridge}</script>`
  );
  const virtualConsole = new VirtualConsole();
  const dom = new JSDOM(html, {
    url: 'https://planner.local/',
    runScripts: 'dangerously',
    pretendToBeVisual: true,
    virtualConsole,
    beforeParse(window) {
      const RealDate = window.Date;
      const fixedTime = new RealDate(...FIXED_NOW_PARTS).getTime();
      window.Date = class FixedDate extends RealDate {
        constructor(...args) { super(...(args.length ? args : [fixedTime])); }
        static now() { return fixedTime; }
      };
      window.HTMLElement.prototype.getBoundingClientRect = function () {
        if (this.id && this.id.startsWith('hr-')) {
          return { top: 600, bottom: 624, left: 0, right: 400, width: 400, height: 24 };
        }
        return { top: 0, bottom: 850, left: 0, right: 400, width: 400, height: 850 };
      };
      Object.entries(storage).forEach(([key, value]) => window.localStorage.setItem(key, value));
      if (!native) return;
      window.__nativeCalls = { channels: [], schedules: [], settings: [], widget: [] };
      window.PlannerNative = {
        checkPermissionsJson() { return JSON.stringify({ display: 'granted', exactAlarm: 'granted' }); },
        requestNotificationsPermission(callbackId) {
          window.queueMicrotask(() => window.__PlannerNativePermissionResult(callbackId, 'granted', 'granted'));
        },
        createChannelJson(raw) { window.__nativeCalls.channels.push(JSON.parse(raw)); return '{}'; },
        scheduleJson(raw) {
          const payload = JSON.parse(raw);
          window.__nativeCalls.schedules.push(payload);
          return JSON.stringify({ notifications: payload.notifications.map(({ id }) => ({ id })) });
        },
        cancelJson() { return '{}'; },
        getPendingJson() { return JSON.stringify({ notifications: [] }); },
        openNotificationChannelSettingsJson(raw) {
          window.__nativeCalls.settings.push(JSON.parse(raw));
          return '{}';
        },
        writeFileJson() { return JSON.stringify({ uri: 'content://planner/backup.json' }); },
        getUriJson() { return JSON.stringify({ uri: 'content://planner/backup.json' }); },
        shareJson() { return '{}'; },
        widgetSyncJson(raw) { window.__nativeCalls.widget.push(JSON.parse(raw)); return '{}'; },
        widgetTakePendingJson() {
          const pending = window.__widgetPending || [];
          window.__widgetPending = [];
          return JSON.stringify({ pending });
        }
      };
      window.__widgetPending = storage.__widgetPending ? JSON.parse(storage.__widgetPending) : [];
    }
  });
  await delay();
  return dom;
}

async function main() {
  const failures = [];

  async function test(name, body) {
    let dom;
    try {
      dom = await body();
      console.log(`PASS ${name}`);
    } catch (error) {
      failures.push({ name, error });
      console.error(`FAIL ${name}: ${error.message}`);
    } finally {
      if (dom) dom.window.close();
    }
  }

  await test('clicking a report task opens that exact task for editing', async () => {
    const dom = await openApp({
      plannerEntries: plannerData({
        entries: { '2026-08-28-10-0': { text: 'کار گزارش', done: false, priority: 2 } }
      })
    });
    const { document } = dom.window;
    document.querySelector('.tab[data-view="report"]').click();
    const rows = [...document.querySelectorAll('.repitem')].filter(row => row.textContent.includes('کار گزارش'));
    assert.equal(rows.length, 1);
    rows[0].click();
    assert.equal(document.getElementById('qaOvl').classList.contains('open'), true, 'tapping a task shows the quick actions');
    document.getElementById('qaEdit').click();
    assert.equal(document.getElementById('ovl').classList.contains('open'), true);
    assert.equal(document.getElementById('mInput').value, 'کار گزارش');
    return dom;
  });

  await test('returning to the app restores the current week and current-time position', async () => {
    const dom = await openApp();
    const { document } = dom.window;
    document.getElementById('wPrev').click();
    assert.equal(document.querySelectorAll('#grid thead th.today').length, 0);
    dom.window.dispatchEvent(new dom.window.Event('plannerresume'));
    await delay();
    assert.equal(document.querySelectorAll('#grid thead th.today').length, 1);
    assert.ok(document.querySelector('#viewWeek .scroll').scrollTop > 0);
    return dom;
  });

  await test('a recurring task with a selected time appears in the timed grid', async () => {
    const dom = await openApp();
    const { document } = dom.window;
    document.getElementById('openRecurBtn').click();
    document.getElementById('recurInput').value = 'تکرار ساعت‌دار';
    document.getElementById('recTimeToggle').click();
    document.getElementById('recHourSel').value = '14';
    document.getElementById('recMinSel').value = '15';
    document.getElementById('recurAddBtn').click();
    await delay();
    const timed = [...document.querySelectorAll('#grid .chip')].filter(el => el.textContent.includes('تکرار ساعت‌دار'));
    assert.equal(timed.length, 1);
    document.querySelector('.tab[data-view="day"]').click();
    const untimed = [...document.querySelectorAll('#dayUntimedWrap .utitem')].filter(el => el.textContent.includes('تکرار ساعت‌دار'));
    assert.equal(untimed.length, 0);
    return dom;
  });

  await test('timed recurring reminders use the selected in-app sound channel', async () => {
    const dom = await openApp({
      plannerEntries: plannerData({
        recurring: [{
          id: 'daily-1', text: 'اعلان تکراری', freq: 'daily', dows: [], dow: 0,
          priority: 0, startISO: '2026-08-28', h: 14, m: 15
        }]
      }),
      plannerNotify: JSON.stringify({ enabled: true, lead: 0, morningOn: false, sound: 'soft' })
    }, true);
    await delay(50);
    const notifications = dom.window.__nativeCalls.schedules.flatMap(payload => payload.notifications);
    const recurring = notifications.find(item => item.title.includes('اعلان تکراری'));
    assert.ok(recurring, 'expected a scheduled notification for the timed recurring task');
    assert.equal(recurring.channelId, 'planner-reminders-soft-v2');
    assert.equal(recurring.sound, 'planner_soft');
    return dom;
  });

  await test('notification settings expose bundled sounds and Android channel settings', async () => {
    const dom = await openApp({}, true);
    const { document } = dom.window;
    document.getElementById('openNotifBtn').click();
    assert.equal(document.querySelectorAll('[data-sound]').length, 5);
    assert.equal(document.querySelectorAll('#ntfSystemSound').length, 1);
    document.getElementById('ntfSystemSound').click();
    await delay();
    assert.equal(dom.window.__nativeCalls.settings.length, 1);
    assert.ok(dom.window.__nativeCalls.settings[0].channelId.startsWith('planner-reminders-'));
    return dom;
  });

  await test('data saved by 1.1 (15-minute slots) is migrated to 5-minute slots once', async () => {
    const dom = await openApp({
      plannerEntries: plannerData({
        entries: {
          '2026-08-28-10-0': { text: 'قدیمی', done: false, priority: 1 },
          '2026-08-28-10-15': { text: 'قدیمی', done: false, priority: 1 }
        }
      })
    });
    const saved = storedData(dom.window.localStorage.getItem('plannerEntries'));
    assert.equal(saved.slotStep, 5);
    assert.equal(Object.keys(saved.entries).length, 6);
    assert.ok(dom.window.localStorage.getItem('plannerEntriesV11'), 'expected a copy of the 1.1 data');
    dom.window.document.querySelector('.tab[data-view="day"]').click();
    const time = dom.window.document.querySelector('#dayList .agtime').textContent;
    assert.equal(time, '۱۰:۰۰ - ۱۰:۳۰');
    return dom;
  });

  await test('a 10-minute task at 9:05 with its own color is saved and drawn in the grid', async () => {
    const dom = await openApp();
    const { document, localStorage } = dom.window;
    document.querySelector('.tab[data-view="day"]').click();
    document.getElementById('dAdd').click();
    document.getElementById('mInput').value = 'کار کوتاه';
    document.getElementById('hourSel').value = '9';
    document.getElementById('minSel').value = '5';
    [...document.querySelectorAll('#durBox .schip')].find(b => b.dataset.mins === '10').click();
    document.querySelector('#colorBox [data-color="purple"]').click();
    document.getElementById('mSave').click();
    await delay();
    const saved = storedData(localStorage.getItem('plannerEntries')).entries;
    assert.deepEqual(Object.keys(saved).sort(), ['2026-08-28-9-10', '2026-08-28-9-5']);
    assert.equal(saved['2026-08-28-9-5'].color, 'purple');
    const chip = [...document.querySelectorAll('#grid .chip')].find(el => el.textContent.includes('کار کوتاه'));
    assert.ok(chip, 'expected the task in the week grid');
    assert.ok(chip.getAttribute('style').includes('275'), 'expected the purple color');
    assert.equal(chip.getAttribute('title'), '۹:۰۵');
    chip.click();
    document.getElementById('qaEdit').click();
    assert.equal(document.getElementById('mInput').value, 'کار کوتاه');
    assert.equal(document.getElementById('minSel').value, '5');
    return dom;
  });

  await test('two short tasks inside one 15-minute row are both shown and editable', async () => {
    const dom = await openApp({
      plannerEntries: JSON.stringify({ slotStep: 5, entries: {
        '2026-08-28-11-0': { text: 'اول', done: false, priority: 0 },
        '2026-08-28-11-10': { text: 'دوم', done: false, priority: 0, color: 'red' }
      }, untimed: {}, backlog: [], recurring: [], recurEx: {}, notes: {} })
    });
    const { document } = dom.window;
    const chips = [...document.querySelectorAll('#grid .chipStack .chip')];
    assert.equal(chips.length, 2);
    chips[1].click();
    assert.ok(document.getElementById('qaTitle').textContent.includes('دوم'));
    return dom;
  });

  await test('one reminder per task, not one per time slot', async () => {
    const dom = await openApp({
      plannerEntries: JSON.stringify({ slotStep: 5, entries: {
        '2026-08-28-15-0': { text: 'یک ساعته', done: false }, '2026-08-28-15-5': { text: 'یک ساعته', done: false },
        '2026-08-28-15-10': { text: 'یک ساعته', done: false }, '2026-08-28-15-15': { text: 'یک ساعته', done: false }
      }, untimed: {}, backlog: [], recurring: [], recurEx: {}, notes: {} }),
      plannerNotify: JSON.stringify({ enabled: true, lead: 0, morningOn: false, sound: 'default' })
    }, true);
    await delay(50);
    const notifications = dom.window.__nativeCalls.schedules.flatMap(p => p.notifications)
      .filter(n => n.title.includes('یک ساعته'));
    assert.equal(notifications.length, 1);
    return dom;
  });

  await test('the widget receives today\'s tasks and ticks made on it are applied', async () => {
    const dom = await openApp({
      plannerEntries: JSON.stringify({ slotStep: 5, entries: {
        '2026-08-28-16-0': { text: 'ویجت ساعت‌دار', done: false, color: 'blue' },
        '2026-08-28-16-5': { text: 'ویجت ساعت‌دار', done: false, color: 'blue' }
      }, untimed: { '2026-08-28': [{ id: 'u1', text: 'ویجت بدون ساعت', done: false }] },
      backlog: [], recurring: [], recurEx: {}, notes: {} }),
      __widgetPending: JSON.stringify([{ ref: 'u|2026-08-28|u1', done: true }, { ref: 't|2026-08-28-16-0', done: true }])
    }, true);
    await delay(50);
    const saved = storedData(dom.window.localStorage.getItem('plannerEntries'));
    assert.equal(saved.untimed['2026-08-28'][0].done, true);
    assert.equal(saved.entries['2026-08-28-16-0'].done, true);
    assert.equal(saved.entries['2026-08-28-16-5'].done, true);
    const syncs = dom.window.__nativeCalls.widget;
    assert.ok(syncs.length > 0, 'expected a widget sync');
    const days = syncs[syncs.length - 1].days;
    assert.ok(days.some(d => d.iso === '2026-08-22'), 'the week widget needs the days since Saturday');
    assert.equal(days[0].iso, '2026-08-21', 'a week back for the list widget arrows (3.3.3)');
    const today = days.find(d => d.iso === '2026-08-28');
    assert.ok(today, 'today is mirrored');
    assert.equal(days[days.length - 1].iso, '2026-09-11', 'two weeks ahead for the list widget arrows (3.3.3)');
    assert.equal(today.items[0].min, 16 * 60);
    assert.equal(today.items.length, 2);
    assert.ok(today.items.every(i => i.done));
    assert.match(today.items[0].color, /^#[0-9a-f]{6}$/);
    return dom;
  });

  await test('with a password set, the widget hides tasks unless allowed', async () => {
    const dom = await openApp({ plannerEntries: plannerData(), plannerPassHash: 'x' }, true);
    assert.equal(dom.window.PlannerWidget.payload().hidden, true);
    dom.window.localStorage.setItem('plannerWidgetShowLocked', '1');
    assert.equal(dom.window.PlannerWidget.payload().hidden, false);
    return dom;
  });

  await test('a "back to now" button appears only away from the current week/day/month/year', async () => {
    const dom = await openApp();
    const { document } = dom.window;
    const shown = id => document.getElementById(id).style.display !== 'none';
    assert.equal(shown('nowBtn'), false);
    document.getElementById('wNext').click();
    assert.equal(shown('nowBtn'), true);
    document.getElementById('nowBtn').click();
    assert.equal(shown('nowBtn'), false);
    document.querySelector('.tab[data-view="day"]').click();
    assert.equal(shown('dTodayBtn'), false);
    document.getElementById('dPrev').click();
    assert.equal(shown('dTodayBtn'), true);
    document.querySelector('.tab[data-view="month"]').click();
    assert.equal(shown('mThisBtn'), false);
    document.getElementById('mNext').click();
    assert.equal(shown('mThisBtn'), true);
    document.getElementById('mThisBtn').click();
    assert.equal(shown('mThisBtn'), false);
    document.querySelector('.tab[data-view="year"]').click();
    assert.equal(shown('yThisBtn'), false);
    document.getElementById('yNext').click();
    assert.equal(shown('yThisBtn'), true);
    // planning starts at 1 Farvardin 1405: the year view can't go back past 1405 (past button sits on the right)
    document.getElementById('yThisBtn').click();
    document.getElementById('yPrev').click();
    assert.equal(document.getElementById('yLabel').textContent, '۱۴۰۵');
    assert.equal(document.getElementById('yPrev').disabled, true);
    return dom;
  });

  await test('quick actions mark a task done and celebrate a finished day', async () => {
    const dom = await openApp({
      plannerEntries: JSON.stringify({ slotStep: 5, entries: {
        '2026-08-28-13-0': { text: 'تنها کار', done: false }, '2026-08-28-13-5': { text: 'تنها کار', done: false }
      }, untimed: {}, backlog: [], recurring: [], recurEx: {}, notes: {} })
    });
    const { document, localStorage } = dom.window;
    [...document.querySelectorAll('#grid .chip')].find(c => c.textContent.includes('تنها کار')).click();
    document.getElementById('qaDone').click();
    await delay();
    const saved = storedData(localStorage.getItem('plannerEntries')).entries;
    assert.equal(saved['2026-08-28-13-0'].done, true);
    assert.equal(saved['2026-08-28-13-5'].done, true);
    assert.ok(document.querySelector('.confetti'), 'expected the end-of-day celebration');
    return dom;
  });

  await test('checklist items and a tag are saved with a task', async () => {
    const dom = await openApp();
    const { document, localStorage } = dom.window;
    document.querySelector('.tab[data-view="day"]').click();
    document.getElementById('dAdd').click();
    document.getElementById('mInput').value = 'سفر';
    document.getElementById('clInput').value = 'بلیت';
    document.getElementById('clAdd').click();
    document.getElementById('clInput').value = 'چمدان';
    document.getElementById('clAdd').click();
    document.querySelector('#tagBox [data-tag="شخصی"]').click();
    document.getElementById('mSave').click();
    await delay();
    const d = storedData(localStorage.getItem('plannerEntries'));
    assert.equal(d.entries['2026-08-28-9-0'].tag, 'شخصی');
    assert.equal(d.checklists['t|2026-08-28-9-0'].length, 2);
    assert.ok(document.getElementById('dayList').textContent.includes('۰/۲'));
    return dom;
  });

  await test('quiet hours drop reminders inside the window', async () => {
    const quiet = [0,1,2,3,4,5,6].map(() => ({ on: true, from: '12:00', to: '18:00' }));
    const dom = await openApp({
      plannerEntries: JSON.stringify({ slotStep: 5, entries: {
        '2026-08-28-15-0': { text: 'در سکوت', done: false }, '2026-08-28-19-0': { text: 'بعد از سکوت', done: false }
      }, untimed: {}, backlog: [], recurring: [], recurEx: {}, notes: {} }),
      plannerNotify: JSON.stringify({ enabled: true, lead: 0, morningOn: false, eveningOn: false, sound: 'default', quietOn: true, quiet })
    }, true);
    await delay(50);
    const titles = dom.window.__nativeCalls.schedules.flatMap(p => p.notifications).map(n => n.title).join('|');
    assert.ok(!titles.includes('در سکوت'));
    assert.ok(titles.includes('بعد از سکوت'));
    const n = dom.window.__nativeCalls.schedules.flatMap(p => p.notifications).find(x => x.title.includes('بعد از سکوت'));
    assert.equal(n.ref, 't|2026-08-28-19-0');
    return dom;
  });

  await test('habits can be added and ticked for today', async () => {
    const dom = await openApp();
    const { document, localStorage } = dom.window;
    document.getElementById('openHabitsBtn').click();
    document.getElementById('habitName').value = 'آب';
    document.getElementById('habitAdd').click();
    await delay();
    document.querySelector('#habitList .hDot.today').click();
    await delay();
    const d = storedData(localStorage.getItem('plannerEntries'));
    assert.equal(d.habits.length, 1);
    assert.equal(d.habitLog[d.habits[0].id]['2026-08-28'], true);
    return dom;
  });

  await test('quick add understands day, time, duration, tag and urgency', async () => {
    const dom = await openApp();
    const { document, localStorage } = dom.window;
    document.querySelector('.tab[data-view="day"]').click();
    const inp = document.getElementById('quickAddInput');
    inp.value = 'فردا ساعت ۸:۱۵ کلاس ریاضی ۹۰ دقیقه #مطالعه';
    document.getElementById('quickAddBtn').click();
    await delay();
    inp.value = '! تمدید بیمه';
    document.getElementById('quickAddBtn').click();
    await delay();
    const d = storedData(localStorage.getItem('plannerEntries'));
    const keys = Object.keys(d.entries).filter(k => k.startsWith('2026-08-29-'));
    assert.equal(keys.length, 18);
    assert.equal(d.entries['2026-08-29-8-15'].text, 'کلاس ریاضی');
    assert.equal(d.entries['2026-08-29-8-15'].tag, 'مطالعه');
    assert.ok(d.entries['2026-08-29-9-40'] && !d.entries['2026-08-29-9-45']);
    assert.equal(d.untimed['2026-08-28'][0].text, 'تمدید بیمه');
    assert.equal(d.untimed['2026-08-28'][0].priority, 3);
    assert.ok(document.getElementById('dayFocus').textContent.includes('تمدید بیمه'));
    return dom;
  });

  await test('recurring rules: every N days, duration, description and two reminders', async () => {
    const dom = await openApp({
      plannerEntries: plannerData({ recurring: [
        { id: 'cls', text: 'کلاس', freq: 'daily', dows: [], dow: 0, priority: 0, startISO: '2026-08-28', h: 14, m: 0, mins: 90, remN: 2, desc: 'سالن ۲' }
      ] }),
      plannerNotify: JSON.stringify({ enabled: true, lead: 0, morningOn: false })
    }, true);
    await delay(50);
    const { document, localStorage } = dom.window;
    const cell = [...document.querySelectorAll('#grid td')].find(td => td.textContent.includes('کلاس'));
    assert.equal(+cell.getAttribute('rowspan'), 6);
    const n = dom.window.__nativeCalls.schedules.flatMap(p => p.notifications).filter(x => x.title.includes('کلاس') && x.body.includes('سالن ۲'));
    assert.ok(n.length >= 2, 'two reminders for today');
    document.getElementById('openRecurBtn').click();
    document.getElementById('recurInput').value = 'آب دادن گل‌ها';
    document.getElementById('recFreqInterval').click();
    document.getElementById('recEverySel').value = '3';
    document.getElementById('recurAddBtn').click();
    await delay();
    const r = storedData(localStorage.getItem('plannerEntries')).recurring.find(x => x.text === 'آب دادن گل‌ها');
    assert.equal(r.freq, 'interval'); assert.equal(r.every, 3); assert.equal(r.remN, 2);
    return dom;
  });

  await test('countdowns are saved and shown on the day page', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ countdowns: [{ id: 'c1', text: 'امتحان فیزیک', iso: '2026-09-02' }] }) });
    const { document } = dom.window;
    document.querySelector('.tab[data-view="day"]').click();
    assert.ok(document.getElementById('dayCountdowns').textContent.includes('امتحان فیزیک'));
    assert.ok(document.getElementById('dayCountdowns').textContent.includes('۵ روز'));
    return dom;
  });

  await test('official holidays: fixed solar days, published 1405 lunar days and computed later years', async () => {
    const dom = await openApp();
    const { document } = dom.window;
    document.querySelector('.tab[data-view="month"]').click();
    const sel = document.getElementById('monthSel'), ysel = document.getElementById('yearSel');
    ysel.value = '1405'; ysel.onchange(); sel.value = '4'; sel.onchange();
    let txt = document.querySelector('.holiList').textContent;
    assert.ok(txt.includes('تاسوعای حسینی') && txt.includes('عاشورای حسینی'));
    assert.ok(!txt.includes('تقریبی'));
    sel.value = '1'; sel.onchange();
    txt = document.querySelector('.holiList').textContent;
    assert.ok(txt.includes('عید نوروز') && txt.includes('روز طبیعت'));
    ysel.value = '1410'; ysel.onchange(); sel.value = '11'; sel.onchange();
    assert.ok(document.querySelector('.holiList').textContent.includes('پیروزی انقلاب اسلامی'));
    assert.equal([...ysel.options].pop().value, '1420');
    assert.equal(ysel.options[0].value, '1405');
    return dom;
  });

  await test('planning hours and "my days" in the week view follow the settings', async () => {
    const dom = await openApp({ plannerPrefs: JSON.stringify({ gridStart: 7, gridEnd: 22, weekDays: [1,1,1,1,1,0,0], weekMode: 'custom' }) });
    const { document } = dom.window;
    const rails = [...document.querySelectorAll('#grid th.rail')];
    assert.equal(rails[0].textContent, '۷:۰۰');
    assert.equal(rails[rails.length - 1].textContent, '۲۱:۴۵');
    assert.equal(document.querySelectorAll('#grid thead th:not(.corner)').length, 5);
    assert.equal(document.getElementById('wDaysBtn').textContent, 'روزهای من');
    document.getElementById('wDaysBtn').click();
    assert.equal(document.querySelectorAll('#grid thead th:not(.corner)').length, 7);
    assert.equal(document.getElementById('wDaysBtn').textContent, 'همهٔ روزها');
    return dom;
  });

  await test('unfinished tasks move to the next day without overwriting, with undo', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ slotStep: 5, entries: {
      '2026-08-28-10-0': { text: 'گزارش', done: false }, '2026-08-29-10-0': { text: 'جلسه', done: false } },
      untimed: { '2026-08-28': [{ id: 'u1', text: 'خرید', done: false }] } }) });
    const { document, localStorage } = dom.window;
    document.querySelector('.tab[data-view="day"]').click();
    const btn = document.getElementById('dMoveOpen');
    assert.notEqual(btn.style.display, 'none');
    btn.click(); await delay();
    let d = storedData(localStorage.getItem('plannerEntries'));
    assert.equal(d.entries['2026-08-29-10-0'].text, 'جلسه');
    assert.equal(d.entries['2026-08-28-10-0'], undefined);
    assert.deepEqual(d.untimed['2026-08-29'].map(x => x.text).sort(), ['خرید', 'گزارش']);
    document.querySelector('#toast .undoBtn').click(); await delay();
    d = storedData(localStorage.getItem('plannerEntries'));
    assert.equal(d.entries['2026-08-28-10-0'].text, 'گزارش');
    return dom;
  });

  await test('search finds tasks by #tag', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ slotStep: 5, entries: { '2026-08-28-10-0': { text: 'دویدن', done: false, tag: 'ورزش' } } }) });
    const { document } = dom.window;
    document.getElementById('openSearchBtn').click();
    const inp = document.getElementById('searchInput');
    inp.value = '#ورزش'; inp.dispatchEvent(new dom.window.Event('input'));
    await delay();
    assert.ok(document.getElementById('searchResults').textContent.includes('دویدن'));
    return dom;
  });

  await test('tasks can be ticked from the month view day sheet', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ slotStep: 5, entries: { '2026-08-28-10-0': { text: 'جلسه', done: false } },
      untimed: { '2026-08-28': [{ id: 'u1', text: 'خرید', done: false }] } }) });
    const { document, localStorage } = dom.window;
    document.querySelector('.tab[data-view="month"]').click();
    document.querySelector('.mday[data-y="2026"][data-mo="8"][data-da="28"]').click();
    document.querySelector('#agList .tickBtn').click(); await delay();
    document.querySelector('#agUntimedWrap .tickBtn').click(); await delay();
    const d = storedData(localStorage.getItem('plannerEntries'));
    assert.equal(d.entries['2026-08-28-10-0'].done, true);
    assert.equal(d.untimed['2026-08-28'][0].done, true);
    assert.ok(document.getElementById('agOvl').classList.contains('open'));
    return dom;
  });

  await test('the focus timer is offered only for tasks still ahead', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ slotStep: 5, entries: {
      '2026-08-28-10-0': { text: 'گذشته', done: false }, '2026-08-28-15-0': { text: 'آینده', done: false } } }) });
    const { document } = dom.window;
    document.querySelector('.tab[data-view="day"]').click(); await delay();
    const rows = [...document.querySelectorAll('#dayList .agitem')];
    assert.ok(rows[0].classList.contains('past'), 'a finished time slot is greyed');
    assert.ok(!rows[1].classList.contains('past'));
    rows[0].click();
    assert.equal(document.getElementById('qaFocus').style.display, 'none');
    document.getElementById('qaClose').click();
    rows[1].click();
    assert.equal(document.getElementById('qaFocus').style.display, '');
    return dom;
  });

  await test('past-time grey level follows the setting', async () => {
    const dom = await openApp({ plannerPrefs: JSON.stringify({ pastLvl: 70 }) });
    assert.equal(dom.window.document.documentElement.style.getPropertyValue('--pastA'), '0.7');
    return dom;
  });

  await test('English interface: left-to-right, translated labels, Latin digits, English quick add', async () => {
    const dom = await openApp({ plannerPrefs: JSON.stringify({ lang: 'en' }) });
    const { document, localStorage } = dom.window;
    await delay();
    assert.equal(document.documentElement.dir, 'ltr');
    assert.equal(document.querySelector('.tab[data-view="day"]').textContent.trim(), 'Day');
    assert.ok(!/[۰-۹]/.test(document.getElementById('grid').textContent), 'no Persian digits');
    document.querySelector('.tab[data-view="day"]').click(); await delay();
    document.getElementById('quickAddInput').value = 'tomorrow at 16:30 team call 45 min';
    document.getElementById('quickAddBtn').click(); await delay();
    const d = storedData(localStorage.getItem('plannerEntries'));
    const k = Object.keys(d.entries).filter(x => d.entries[x].text === 'team call');
    assert.ok(k.includes('2026-08-29-16-30'), 'starts tomorrow 16:30: ' + k.join(','));
    assert.equal(k.length, 9, '45 minutes in 5-minute steps');
    return dom;
  });

  await test('game card, now bar and overdue marks on today', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ slotStep: 5, entries: {
      '2026-08-28-10-0': { text: 'صبح', done: false }, '2026-08-28-12-30': { text: 'الان', done: false }, '2026-08-28-15-0': { text: 'بعد', done: false } } }) });
    const { document, localStorage } = dom.window;
    await delay();
    assert.ok(document.getElementById('nowBar').textContent.includes('الان'), 'current task shown at the top');
    assert.ok(document.querySelector('#nowBar .nowOd'), 'missed task count shown');
    document.querySelector('.tab[data-view="day"]').click(); await delay();
    assert.ok(document.querySelector('#dayList .agitem.overdue'), 'the 10:00 task is marked overdue');
    assert.equal(document.querySelectorAll('#dayGame .gCh').length, 3, 'three daily challenges');
    document.querySelector('#nowBar [data-nowtick]').click(); await delay();
    const d = storedData(localStorage.getItem('plannerEntries'));
    assert.equal(d.entries['2026-08-28-12-30'].done, true);
    assert.ok(document.querySelector('#dayGame .gLvl'), 'level shown');
    return dom;
  });

  await test('tick history, counselor report and its verification code', async () => {
    const dom = await openApp({ plannerEntries: plannerData({ slotStep: 5, entries: {
      '2026-08-28-10-0': { text: 'ریاضی', done: false }, '2026-08-28-12-30': { text: 'فیزیک', done: false } } }) });
    const { document, localStorage } = dom.window;
    await delay();
    document.querySelector('.tab[data-view="day"]').click(); await delay();
    document.querySelector('#dayList [data-tick="1"]').click(); await delay();
    const A = JSON.parse(localStorage.getItem('plannerAudit'));
    assert.equal(A.ev.length, 1, 'one event for the whole block');
    assert.equal(A.ev[0].r, 't|2026-08-28-12-30');
    assert.equal(A.ev[0].a, 'done');
    document.querySelector('.tab[data-view="report"]').click();
    document.getElementById('rptOpen').click();
    document.querySelector('[data-rrange="week"]').click();
    document.getElementById('rptMake').click();
    const body = document.getElementById('rptBody').textContent;
    assert.ok(body.includes('اعتبار تیک‌ها'));
    const code = document.querySelector('.rCode b').textContent;
    document.getElementById('rptVerifyIn').value = code; document.getElementById('rptVerifyBtn').click();
    assert.ok(document.getElementById('rptVerifyOut').textContent.includes('کد معتبر است'));
    document.getElementById('rptVerifyIn').value = code.replace(/^./, c => c==='A'?'B':'A'); document.getElementById('rptVerifyBtn').click();
    assert.ok(document.getElementById('rptVerifyOut').textContent.includes('معتبر نیست'), 'a changed code is rejected');
    return dom;
  });

  if (failures.length) {
    console.error(`\n${failures.length} behavior test(s) failed`);
    process.exitCode = 1;
  }
}

main().catch(error => {
  console.error(error);
  process.exitCode = 1;
}).finally(() => process.exit());
