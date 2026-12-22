#!/usr/bin/env python3
"""Uploads an APK to AppGallery Connect as a draft version.

It never submits the app for review: that stays a manual step in AppGallery Connect.

Usage: AGC_CLIENT_ID=... AGC_CLIENT_SECRET=... appgallery_draft.py <package name> <apk>
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

API = os.environ.get("AGC_API_URL", "https://connect-api.cloud.huawei.com/api")
PACKAGE_FILE = 5  # "fileType" of an APK or AAB


def send(what, method, url, body=None, headers=None, timeout=60):
    request = urllib.request.Request(url, data=body, headers=headers or {}, method=method)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return response.read()
    except urllib.error.HTTPError as error:
        detail = error.read().decode(errors="replace")[:500]
        sys.exit(f"Could not {what}: HTTP {error.code} {detail}")
    except OSError as error:
        sys.exit(f"Could not {what}: {error}")


def call(what, method, path, body=None, headers=None):
    """Calls the API. It reports most errors with HTTP 200 and a non-zero "ret" code."""
    data = None if body is None else json.dumps(body).encode()
    raw = send(what, method, f"{API}{path}", data, {"Content-Type": "application/json", **(headers or {})})
    result = json.loads(raw)
    ret = result.get("ret") or {}
    if ret.get("code", 0) != 0:
        sys.exit(f"Could not {what}: {ret.get('msg')} (code {ret.get('code')})")
    return result


def main():
    package, apk = sys.argv[1:]
    client_id = os.environ["AGC_CLIENT_ID"]

    token = call("sign in to AppGallery Connect", "POST", "/oauth2/v1/token", {
        "grant_type": "client_credentials",
        "client_id": client_id,
        "client_secret": os.environ["AGC_CLIENT_SECRET"],
    }).get("access_token")
    if not token:
        sys.exit("Could not sign in to AppGallery Connect: check the API client ID and key")
    auth = {"client_id": client_id, "Authorization": f"Bearer {token}"}

    apps = call("find the app", "GET", "/publish/v2/appid-list?" + urllib.parse.urlencode({"packageName": package}),
                headers=auth).get("appids")
    if not apps:
        sys.exit(f"{package} is not in AppGallery Connect yet: create the app there first")
    app_id = apps[0]["value"]

    with open(apk, "rb") as file:
        content = file.read()
    name = os.path.basename(apk)
    target = call("get an upload address", "GET", "/publish/v2/upload-url/for-obs?" + urllib.parse.urlencode({
        "appId": app_id, "fileName": name, "contentLength": len(content), "suffix": "apk",
    }), headers=auth)["urlInfo"]
    print(f"Uploading {name} ({len(content) / 1e6:.1f} MB)")
    send("upload the APK", "PUT", target["url"], content, target["headers"], timeout=600)

    call("add the APK to the draft", "PUT", "/publish/v2/app-file-info?" + urllib.parse.urlencode({"appId": app_id}), {
        "fileType": PACKAGE_FILE,
        "files": [{"fileName": name, "fileDestUrl": target["objectId"]}],
    }, auth)
    print("Draft updated. Review it and submit it in AppGallery Connect.")


if __name__ == "__main__":
    main()
