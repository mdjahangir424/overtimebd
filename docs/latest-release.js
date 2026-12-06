/* Keep website download actions in sync with the latest published GitHub Release.
   The static links in index.html remain usable if JavaScript or the metadata request fails. */
(function () {
  'use strict';

  var META_URL = './update.json';
  var REPO_RELEASES = 'https://github.com/mdjahangir424/overtimebd/releases/';

  function isTrustedReleaseUrl(value, prefix) {
    return typeof value === 'string' && value.indexOf(prefix) === 0 &&
      value.indexOf('https://github.com/mdjahangir424/overtimebd/') === 0;
  }

  function applyLatestRelease(data) {
    if (!data || typeof data.version !== 'string' ||
        !/^\\d+\\.\\d+\\.\\d+(?:[-+][0-9A-Za-z.-]+)?$/.test(data.version)) {
      throw new Error('Invalid release metadata');
    }

    var apkUrl = isTrustedReleaseUrl(data.apk_url, REPO_RELEASES + 'releases/download/')
      ? data.apk_url : null;
    var releaseUrl = isTrustedReleaseUrl(data.release_url, REPO_RELEASES + 'tag/')
      ? data.release_url : null;

    if (!apkUrl || !releaseUrl) {
      throw new Error('Untrusted release URL');
    }

    document.querySelectorAll('[data-latest-apk]').forEach(function (link) {
      link.href = apkUrl;
    });
    document.querySelectorAll('[data-latest-release]').forEach(function (link) {
      link.href = releaseUrl;
    });
    document.querySelectorAll('[data-latest-version]').forEach(function (node) {
      node.textContent = data.version;
    });
  }

  fetch(META_URL + '?t=' + Date.now(), { cache: 'no-store' })
    .then(function (response) {
      if (!response.ok) throw new Error('Could not load latest release metadata');
      return response.json();
    })
    .then(applyLatestRelease)
    .catch(function (error) {
      // Keep the working static fallback links; never block the landing page.
      if (window.console && console.warn) console.warn('Latest release info unavailable:', error);
    });
})();
