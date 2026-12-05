(function () {
  'use strict';

  var nativeBridge = window.PlannerNative;
  if (!nativeBridge) return;

  function decode(raw) {
    var value = raw ? JSON.parse(raw) : {};
    if (value && value.error) throw new Error(value.error);
    return value || {};
  }

  function call(method, options) {
    return Promise.resolve().then(function () {
      return decode(nativeBridge[method](JSON.stringify(options || {})));
    });
  }

  var permissionResolvers = Object.create(null);
  var permissionSequence = 0;

  window.__PlannerNativePermissionResult = function (callbackId, display, exactAlarm) {
    var resolver = permissionResolvers[callbackId];
    if (!resolver) return;
    delete permissionResolvers[callbackId];
    resolver.resolve({ display: display, exactAlarm: exactAlarm });
  };

  var LocalNotifications = {
    checkPermissions: function () {
      return Promise.resolve().then(function () {
        return decode(nativeBridge.checkPermissionsJson());
      });
    },
    requestPermissions: function () {
      return new Promise(function (resolve, reject) {
        var callbackId = 'permission-' + Date.now() + '-' + (++permissionSequence);
        permissionResolvers[callbackId] = { resolve: resolve, reject: reject };
        try {
          nativeBridge.requestNotificationsPermission(callbackId);
        } catch (error) {
          delete permissionResolvers[callbackId];
          reject(error);
        }
      });
    },
    createChannel: function (options) { return call('createChannelJson', options); },
    openChannelSettings: function (options) { return call('openNotificationChannelSettingsJson', options); },
    schedule: function (options) { return call('scheduleJson', options); },
    cancel: function (options) { return call('cancelJson', options); },
    getPending: function () {
      return Promise.resolve().then(function () {
        return decode(nativeBridge.getPendingJson());
      });
    }
  };

  var Filesystem = {
    Directory: { Cache: 'CACHE', CACHE: 'CACHE' },
    Encoding: { UTF8: 'utf8' },
    writeFile: function (options) { return call('writeFileJson', options); },
    getUri: function (options) { return call('getUriJson', options); }
  };

  var Share = {
    share: function (options) { return call('shareJson', options); }
  };

  window.Capacitor = {
    Plugins: {
      LocalNotifications: LocalNotifications,
      Filesystem: Filesystem,
      Share: Share
    },
    isNativePlatform: function () { return true; },
    getPlatform: function () { return 'android'; },
    convertFileSrc: function (path) { return path; }
  };
})();
