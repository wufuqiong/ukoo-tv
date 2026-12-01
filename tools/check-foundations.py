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


def link_candidates(value):
    if isinstance(value, str):
        return [value]
    if isinstance(value, list):
        return [entry.get('url') if isinstance(entry, dict) else entry
                for entry in value[:30]]
    return []


def search_shape(data):
    """Fixed categorical counters only: never print hostnames, paths, URLs or titles."""
    rows = data['data']['longData']['rows']
    if not isinstance(rows, list):
        raise ValueError('rows are not an array')
    result = dict(rows_with_playlinks=0, rows_with_youku=0, direct=0,
                  official_other_path=0, non_official_host=0, non_https=0,
                  malformed_or_empty=0, value_string=0, value_array=0, value_other=0)
    for row in rows[:100]:
        links = row.get('playlinks') if isinstance(row, dict) else None
        if not isinstance(links, dict):
            continue
        result['rows_with_playlinks'] += 1
        if 'youku' not in links:
            continue
        result['rows_with_youku'] += 1
        value = links['youku']
        result['value_string' if isinstance(value, str) else
               'value_array' if isinstance(value, list) else 'value_other'] += 1
        candidates = link_candidates(value)
        for candidate in candidates or [None]:
            if canonical(candidate):
                result['direct'] += 1
                continue
            if not isinstance(candidate, str) or not candidate or len(candidate) > 2048:
                result['malformed_or_empty'] += 1
                continue
            try:
                parsed = U.urlsplit('https:' + candidate if candidate.startswith('//') else candidate)
                host = parsed.hostname
                if not host or parsed.username is not None or parsed.password is not None or parsed.port not in (None, 443):
                    result['malformed_or_empty'] += 1
                elif parsed.scheme != 'https':
                    result['non_https'] += 1
                elif host == 'youku.com' or host.endswith('.youku.com'):
                    result['official_other_path'] += 1
                else:
                    result['non_official_host'] += 1
            except ValueError:
                result['malformed_or_empty'] += 1
    return result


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
        candidates = link_candidates(link) if mode == 'search' else [link]
        target = next((safe for safe in (canonical(candidate) for candidate in candidates) if safe), None)
        if isinstance(name, str) and name.strip() and target:
            valid.add(target)
    return len(rows), len(valid)


def probe(url, mode, label):
    # Match current app's anonymous request, not a forged device/browser identity.
    opener = R.build_opener(R.ProxyHandler({}), NoRedirect())
    request = R.Request(url, headers={'Accept': 'application/json', 'User-Agent': 'UkooTV/0.7.1'})
    try:
        with opener.open(request, timeout=10) as response:
            status = response.status
            payload = response.read(LIMIT + 1)
        if status != 200 or len(payload) > LIMIT:
            return dict(source=label, status='FAILED', http=status, reason='response_limit_or_status')
        try:
            data = json.loads(payload)
            rows, valid = count_rows(data, mode)
            shape = search_shape(data) if mode == 'search' else {}
        except (ValueError, KeyError, TypeError, UnicodeError):
            return dict(source=label, status='FAILED', http=status, reason='schema_mismatch')
        return dict(source=label, status='PASS' if valid else 'EMPTY', http=status, rows=rows, valid_youku=valid, **shape)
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
    sample = {'data': {'longData': {'rows': [
        {'titleTxt': 'later', 'playlinks': {'youku': [{'url': 'https://redirect.example/'}, {'url': link}]}},
        {'titleTxt': 'other', 'playlinks': {'youku': 'https://www.youku.com/'}},
        {'titleTxt': 'http', 'playlinks': {'youku': 'http://v.youku.com/v_show/id_X1.html'}},
        {'titleTxt': 'none', 'playlinks': {}},
        {'titleTxt': 'empty', 'playlinks': {'youku': []}}]}}}
    assert count_rows(sample, 'search') == (5, 1)
    shape = search_shape(sample)
    assert shape['rows_with_playlinks'] == 5 and shape['rows_with_youku'] == 4
    assert shape['direct'] == 1 and shape['non_official_host'] == 1
    assert shape['official_other_path'] == 1 and shape['non_https'] == 1
    assert shape['malformed_or_empty'] == 1
    assert shape['value_array'] == 2 and shape['value_string'] == 2
    print('PASS: 16 offline fixture assertions')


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
