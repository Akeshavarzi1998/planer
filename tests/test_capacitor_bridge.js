'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const source = fs.readFileSync(
  'app/src/main/assets/capacitor-bridge.js',
  'utf8'
);

let scheduledPayload = null;
let openedSettingsPayload = null;
const windowObject = {};
windowObject.PlannerNative = {
  checkPermissionsJson() {
    return JSON.stringify({ display: 'granted', exactAlarm: 'granted' });
  },
  requestNotificationsPermission(callbackId) {
    queueMicrotask(() => {
      windowObject.__PlannerNativePermissionResult(callbackId, 'granted', 'denied');
    });
  },
  createChannelJson() { return '{}'; },
  scheduleJson(raw) {
    scheduledPayload = JSON.parse(raw);
    return JSON.stringify({ notifications: [{ id: 9 }] });
  },
  cancelJson() { return '{}'; },
  getPendingJson() { return JSON.stringify({ notifications: [{ id: 9 }] }); },
  openNotificationChannelSettingsJson(raw) {
    openedSettingsPayload = JSON.parse(raw);
    return '{}';
  },
  writeFileJson() { return JSON.stringify({ uri: 'content://planner/backup.json' }); },
  getUriJson() { return JSON.stringify({ uri: 'content://planner/backup.json' }); },
  shareJson() { return '{}'; }
};

const context = {
  window: windowObject,
  JSON,
  Date,
  Promise,
  Error,
  queueMicrotask
};
vm.runInNewContext(source, context, { filename: 'capacitor-bridge.js' });

(async () => {
  const capacitor = windowObject.Capacitor;
  assert.equal(capacitor.isNativePlatform(), true);
  assert.equal(capacitor.getPlatform(), 'android');

  const checked = await capacitor.Plugins.LocalNotifications.checkPermissions();
  assert.equal(checked.exactAlarm, 'granted');

  const requested = await capacitor.Plugins.LocalNotifications.requestPermissions();
  assert.equal(requested.display, 'granted');
  assert.equal(requested.exactAlarm, 'denied');

  await capacitor.Plugins.LocalNotifications.schedule({
    notifications: [{ id: 9, schedule: { at: new Date('2026-08-28T12:34:56.789Z') } }]
  });
  assert.equal(scheduledPayload.notifications[0].schedule.at, '2026-08-28T12:34:56.789Z');

  const pending = await capacitor.Plugins.LocalNotifications.getPending();
  assert.equal(pending.notifications[0].id, 9);

  await capacitor.Plugins.LocalNotifications.openChannelSettings({ channelId: 'planner-reminders-soft-v2' });
  assert.equal(openedSettingsPayload.channelId, 'planner-reminders-soft-v2');

  const file = await capacitor.Plugins.Filesystem.writeFile({ path: 'backup.json', data: '{}' });
  assert.equal(file.uri, 'content://planner/backup.json');
  await capacitor.Plugins.Share.share({ url: file.uri });

  console.log('Capacitor bridge behavior passed');
})().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
