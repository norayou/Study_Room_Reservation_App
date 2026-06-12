import os
import re

WORKSPACE = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
RES = os.path.join(WORKSPACE, "app", "src", "main", "res")
UTIL = os.path.join(WORKSPACE, "app", "src", "main", "java", "com", "studyroom", "app", "util")
I18N = os.path.join(UTIL, "I18nManager.java")
DATA = os.path.join(UTIL, "I18nDataStrings.java")

PUT_LINE = re.compile(
    r"""put\s*\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*"((?:\\"|[^"])*)"\s*\)"""
)
PUT_LINE_SQ = re.compile(
    r"""put\s*\(\s*'([^']+)'\s*,\s*'([^']+)'\s*,\s*'((?:\\'|[^'])*)'\s*\)"""
)


def parse_file(path, langs):
    if not os.path.isfile(path):
        raise FileNotFoundError(path)
    with open(path, encoding="utf-8") as f:
        for line in f:
            for pattern in (PUT_LINE, PUT_LINE_SQ):
                m = pattern.search(line)
                if not m:
                    continue
                lang, key, val = m.group(1), m.group(2), m.group(3)
                val = val.replace("\\'", "'").replace('\\"', '"')
                if lang in langs:
                    langs[lang][key] = val
                break


def to_res_name(key):
    return key.replace(".", "_")


def esc(s):
    return (
        s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace("'", "\\'")
        .replace('"', "&quot;")
    )


def write_strings(folder, entries):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for key in sorted(entries.keys(), key=lambda k: to_res_name(k)):
        lines.append(f'    <string name="{to_res_name(key)}">{esc(entries[key])}</string>')
    lines.append("</resources>")
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, "strings.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def main():
    langs = {"zh-CN": {}, "zh-TW": {}, "en-US": {}}
    parse_file(I18N, langs)
    parse_file(DATA, langs)

    extra = {
        "zh-CN": {
            "register.subtitle": "加入我们，开启学习之旅",
            "register.backToLogin": "← 返回登录",
            "register.displayNameHint": "请输入昵称",
            "register.accountHint": "11位手机号或学号",
            "register.passwordHint": "至少6位",
            "register.confirmHint": "请再次输入密码",
            "violations.creditDefault": "100",
        },
        "zh-TW": {
            "register.subtitle": "加入我們，開啟學習之旅",
            "register.backToLogin": "← 返回登錄",
            "register.displayNameHint": "請輸入暱稱",
            "register.accountHint": "11位手機號或學號",
            "register.passwordHint": "至少6位",
            "register.confirmHint": "請再次輸入密碼",
            "register.displayName": "用戶名",
            "register.nameShort": "用戶名至少2個字符",
            "login.accountRequired": "請輸入賬號",
            "login.networkError": "無法連接服務器，請確認後端已啟動且地址正確",
            "profile.defaultUser": "用戶",
            "violations.creditDefault": "100",
        },
        "en-US": {
            "register.subtitle": "Join us and start your study journey",
            "register.backToLogin": "← Back to login",
            "register.displayNameHint": "Enter nickname",
            "register.accountHint": "11-digit phone or student ID",
            "register.passwordHint": "At least 6 characters",
            "register.confirmHint": "Re-enter password",
            "register.displayName": "Display name",
            "register.nameShort": "Display name must be at least 2 characters",
            "login.accountRequired": "Please enter account",
            "login.networkError": "Cannot connect to server. Check backend and URL",
            "profile.defaultUser": "User",
            "violations.creditDefault": "100",
        },
    }
    for lang, items in extra.items():
        langs[lang].update(items)

    for lang in langs:
        if "app.title" in langs[lang]:
            langs[lang]["app_name"] = langs[lang]["app.title"]

    write_strings(os.path.join(RES, "values"), langs["zh-CN"])
    write_strings(os.path.join(RES, "values-zh-rTW"), langs["zh-TW"])
    write_strings(os.path.join(RES, "values-en"), langs["en-US"])
    print("Generated:", len(langs["zh-CN"]), len(langs["zh-TW"]), len(langs["en-US"]))


if __name__ == "__main__":
    main()
