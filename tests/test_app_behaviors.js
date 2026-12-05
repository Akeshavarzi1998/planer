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
    const saved = JSON.parse(dom.window.localStorage.getItem('plannerEntries'));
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
    const saved = JSON.parse(localStorage.getItem('plannerEntries')).entries;
    assert.deepEqual(Object.keys(saved).sort(), ['2026-08-28-9-10', '2026-08-28-9-5']);
    assert.equal(saved['2026-08-28-9-5'].color, 'purple');
    const chip = [...document.querySelectorAll('#grid .chip')].find(el => el.textContent.includes('کار کوتاه'));
    assert.ok(chip, 'expected the task in the week grid');
    assert.ok(chip.getAttribute('style').includes('275'), 'expected the purple color');
    assert.equal(chip.getAttribute('title'), '۹:۰۵');
    chip.click();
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
    assert.equal(document.getElementById('mInput').value, 'دوم');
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
    const saved = JSON.parse(dom.window.localStorage.getItem('plannerEntries'));
    assert.equal(saved.untimed['2026-08-28'][0].done, true);
    assert.equal(saved.entries['2026-08-28-16-0'].done, true);
    assert.equal(saved.entries['2026-08-28-16-5'].done, true);
    const syncs = dom.window.__nativeCalls.widget;
    assert.ok(syncs.length > 0, 'expected a widget sync');
    const today = syncs[syncs.length - 1].days[0];
    assert.equal(today.iso, '2026-08-28');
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

  if (failures.length) {
    console.error(`\n${failures.length} behavior test(s) failed`);
    process.exitCode = 1;
  }
}

main().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
