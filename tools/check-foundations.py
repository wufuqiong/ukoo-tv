#!/usr/bin/env python3
"""One-shot public metadata preflight. No credentials, proxy, redirects or raw payload logs."""
import argparse
import json
import re
import sys
import urllib.error
import urllib.parse as U
import urllib.request as R

CATEGORIES = ('电视剧', '电影', '综艺', '动漫', '少儿', '纪录片')
LIMIT = 2 * 1024 * 1024
DENIED = {401, 403, 429}
VIDEO = re.compile(r'/(?:v_show|v_nextstage)/id_[A-Za-z0-9_=-]{1,150}\.html\Z')

class NoRedirect(R.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def canonical(value):
    if not isinstance(value, str) or len(value) > 2048:
        return None
    try:
        p = U.urlsplit('https:' + value if value.startswith('//') else value)
        if (p.scheme != 'https' or p.hostname != 'v.youku.com' or p.username is not None
                or p.password is not None or p.port not in (None, 443) or not VIDEO.fullmatch(p.path)):
            return None
        result = 'https://v.youku.com' + p.path
        for part in p.query.split('&'):
            if re.fullmatch(r's=[A-Za-z0-9_=-]{1,150}', part):
                return result + '?' + part
        return result
    except ValueError:
        return None


def count_rows(data, mode):
    rows = (data['data']['filterData']['listData'] if mode == 'catalog'
            else data['data']['longData']['rows'])
    if not isinstance(rows, list):
        raise ValueError('rows are not an array')
    valid = set()
    for row in rows[:60 if mode == 'catalog' else 100]:
        if not isinstance(row, dict):
            continue
        if mode == 'catalog':
            name, link = row.get('title'), row.get('videoLink')
        else:
            name = row.get('titleTxt')
            links = row.get('playlinks')
            link = links.get('youku') if isinstance(links, dict) else None
            if isinstance(link, list):
                link = link[0].get('url') if link and isinstance(link[0], dict) else None
        target = canonical(link)
        if isinstance(name, str) and name.strip() and target:
            valid.add(target)
    return len(rows), len(valid)


def probe(url, mode, label):
    # Match current app's anonymous request, not a forged device/browser identity.
    opener = R.build_opener(R.ProxyHandler({}), NoRedirect())
    request = R.Request(url, headers={'Accept': 'application/json', 'User-Agent': 'UkooTV/0.7.0'})
    try:
        with opener.open(request, timeout=10) as response:
            status = response.status
            payload = response.read(LIMIT + 1)
        if status != 200 or len(payload) > LIMIT:
            return dict(source=label, status='FAILED', http=status, reason='response_limit_or_status')
        try:
            rows, valid = count_rows(json.loads(payload), mode)
        except (ValueError, KeyError, TypeError, UnicodeError):
            return dict(source=label, status='FAILED', http=status, reason='schema_mismatch')
        return dict(source=label, status='PASS' if valid else 'EMPTY', http=status, rows=rows, valid_youku=valid)
    except urllib.error.HTTPError as exc:
        return dict(source=label, status='BLOCKED' if exc.code in DENIED else 'FAILED', http=exc.code)
    except (OSError, urllib.error.URLError) as exc:
        return dict(source=label, status='UNREACHABLE', reason=type(exc).__name__)


def self_test():
    link = 'https://v.youku.com/v_show/id_X1.html'
    assert canonical(link + '?token=private&s=series') == link + '?s=series'
    for bad in ('http://v.youku.com/v_show/id_X1.html', 'https://v.youku.com.evil.test/v_show/id_X1.html', 'https://a@v.youku.com/v_show/id_X1.html', 'https://v.youku.com:8443/v_show/id_X1.html', 'file:///tmp/a'):
        assert canonical(bad) is None
    rows = [{'titleTxt': '示例', 'playlinks': {'youku': link}}, {'titleTxt': '重复', 'playlinks': {'youku': [{'url': link}]}}, {'titleTxt': '其他平台', 'playlinks': {'other': link}}, {'titleTxt': '错误', 'playlinks': {'youku': 'https://evil.test/'}}]
    assert count_rows({'data': {'longData': {'rows': rows}}}, 'search') == (4, 1)
    assert count_rows({'data': {'filterData': {'listData': [{'title': '示例', 'videoLink': link}]}}}, 'catalog') == (1, 1)
    assert count_rows({'data': {'longData': {'rows': []}}}, 'search') == (0, 0)
    try:
        count_rows({'data': {'longData': {'rows': {}}}}, 'search')
    except ValueError:
        pass
    else:
        raise AssertionError('malformed schema accepted')
    print('PASS: 10 offline fixture assertions')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--self-test', action='store_true')
    parser.add_argument('--search', action='store_true', help='one public sample query to 360 index')
    parser.add_argument('--catalog', action='store_true', help='explicit catalogue retry; stops at first denial or error')
    args = parser.parse_args()
    if args.self_test:
        self_test()
    results = []
    if args.search:
        results.append(probe('https://api.so.360kan.com/index?' + U.urlencode({'kw': '三体'}), 'search', '360 search'))
    if args.catalog:
        for category in CATEGORIES:
            session = json.dumps({'scene': 'search_component_paging', 'id': 227939}, ensure_ascii=False, separators=(',', ':'))
            params = json.dumps({'type': category, 'sort': 7}, ensure_ascii=False, separators=(',', ':'))
            for page in (1, 2):
                url = 'https://www.youku.com/category/data?' + U.urlencode({'session': session, 'params': params, 'pageNo': page})
                row = probe(url, 'catalog', category + ' page ' + str(page))
                results.append(row)
                if row['status'] != 'PASS':
                    break
            if results[-1]['status'] != 'PASS':
                break
    for row in results:
        print(json.dumps(row, ensure_ascii=False))
    if not (args.self_test or args.search or args.catalog):
        parser.print_help()
        return 2
    return 1 if any(row['status'] != 'PASS' for row in results) else 0


if __name__ == '__main__':
    sys.exit(main())
