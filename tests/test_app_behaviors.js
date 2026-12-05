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
      window.__nativeCalls = { channels: [], schedules: [], settings: [] };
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
        shareJson() { return '{}'; }
      };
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

  if (failures.length) {
    console.error(`\n${failures.length} behavior test(s) failed`);
    process.exitCode = 1;
  }
}

main().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
