import 'dart:convert';
import 'dart:io';

import 'package:dsh_app/remote/hermes/hermes_gateway_direct.dart';
import 'package:dsh_app/remote/hermes/hermes_gateway_client.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  const token = 'test-deployment-token';
  const ticket = 'test_single_use_ticket';
  late HttpServer server;
  late String origin;

  setUp(() async {
    server = await HttpServer.bind(InternetAddress.loopbackIPv4, 0);
    origin = 'http://127.0.0.1:${server.port}';
  });

  tearDown(() => server.close(force: true));

  test('normalizes HTTPS, WSS, port and path without accepting credentials in URLs', () {
    expect(
      hermesGatewayDirectBase(' wss://gateway.example:8443/hermes/api/ws/ ').toString(),
      'https://gateway.example:8443/hermes',
    );
    expect(hermesGatewayDirectBase('wss://gateway.example/api/ws').port, 443);
    for (final bad in [
      'http://192.168.1.50:9119',
      'https://me:secret@gateway.example',
      'https://gateway.example?token=secret',
      'https://gateway.example#secret',
      'ssh://example.com',
    ]) {
      expect(() => hermesGatewayDirectBase(bad), throwsA(isA<HermesGatewayDirectException>()));
    }
  });

  test('deployment token mints a ticket; RPC goes over the WebSocket, not SSH', () async {
    final seen = <String>[];
    server.listen((r) async {
      seen.add('${r.method} ${r.uri.path}');
      if (r.uri.path == '/hermes/api/auth/ws-ticket') {
        expect(r.headers.value('X-Hermes-Session-Token'), token);
        expect(await utf8.decoder.bind(r).join(), isEmpty);
        await _json(r, {'ticket': ticket, 'ttl_seconds': 30});
      } else {
        expect(r.uri.path, '/hermes/api/ws');
        expect(r.uri.queryParameters, isEmpty);
        expect(r.headers.value('origin'), isNull);
        expect(r.headers.value('sec-websocket-protocol')?.split(',').map((value) => value.trim()), [
          'hermes-gateway-v1',
          'hermes-gateway-ticket.$ticket',
        ]);
        expect(r.headers.value('X-Hermes-Session-Token'), isNull);
        await _gateway(r);
      }
    });
    final link = await HermesGatewayDirectLink.connect(
      address: '$origin/hermes',
      signIn: const HermesGatewaySessionToken(token),
    );
    addTearDown(link.close);
    final runtime = await link.client.request('runtime.describe');
    expect(runtime, {
      'session_create': {
        'sources': ['tui'],
      },
    });
    expect(await link.client.request('session.list'), {'sessions': []});
    expect(seen, ['POST /hermes/api/auth/ws-ticket', 'GET /hermes/api/ws']);
  });

  test('ready connection supports session listing, resume, and detach on close', () async {
    final frames = <Map<String, Object?>>[];
    server.listen((r) async {
      if (r.uri.path == '/api/auth/ws-ticket') {
        await _json(r, {'ticket': ticket});
      } else {
        await _gateway(r, received: frames);
      }
    });
    final link = await HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token));
    addTearDown(link.close);

    expect(await link.client.request('runtime.describe'), {
      'session_create': {
        'sources': ['tui'],
      },
    });
    expect(await link.client.request('session.list', const {'scope': 'stored'}), {'sessions': []});
    expect(await link.client.request('session.resume', const {'session_id': 'stored-1'}), {'ok': true});
    await link.close(sessionId: 'active-1', subscriptionId: 'subscription-1');

    expect(frames.map((frame) => frame['method']), [
      'client.capabilities',
      'runtime.describe',
      'session.list',
      'session.resume',
      'session.detach',
    ]);
    expect(frames[3]['params'], {'session_id': 'stored-1'});
    expect(frames[4]['params'], {'session_id': 'active-1', 'subscription_id': 'subscription-1'});
  });

  test('a runtime.describe method error leaves the ticketed socket usable for session reads', () async {
    final methods = <String>[];
    server.listen((r) async {
      if (r.uri.path == '/api/auth/ws-ticket') {
        await _json(r, {'ticket': ticket});
      } else {
        await _gateway(r, received: [], rejectRuntimeDescribe: true, methods: methods);
      }
    });
    final link = await HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token));
    addTearDown(link.close);

    await expectLater(
      link.client.request('runtime.describe'),
      throwsA(isA<HermesGatewayRpcException>().having((error) => error.code, 'code', -32601)),
    );
    expect(await link.client.request('session.list', const {'scope': 'stored'}), {'sessions': []});
    expect(methods, ['client.capabilities', 'runtime.describe', 'session.list']);
  });

  test('a legacy Gateway session list uses only the versioned limit parameter', () async {
    final frames = <Map<String, Object?>>[];
    server.listen((r) async {
      if (r.uri.path == '/api/auth/ws-ticket') {
        await _json(r, {'ticket': ticket});
      } else {
        await _gateway(r, received: frames, rejectRuntimeDescribe: true, rejectScopedList: true);
      }
    });
    final link = await HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token));
    addTearDown(link.close);

    await expectLater(
      link.client.request('runtime.describe'),
      throwsA(isA<HermesGatewayRpcException>().having((error) => error.code, 'code', -32601)),
    );
    expect(await link.client.request('session.list', hermesGatewaySessionListParams(legacy: true)), {'sessions': []});
    expect(frames.last['params'], {'limit': 40});
  });

  test('legacy list, resume, create, and submit use the pre-canonical wire contract', () async {
    final frames = <Map<String, Object?>>[];
    server.listen((r) async {
      if (r.uri.path == '/api/auth/ws-ticket') {
        await _json(r, {'ticket': ticket});
      } else {
        await _gateway(r, received: frames, rejectRuntimeDescribe: true, rejectScopedList: true);
      }
    });
    final link = await HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token));
    addTearDown(link.close);

    await expectLater(
      link.client.request('runtime.describe'),
      throwsA(isA<HermesGatewayRpcException>().having((error) => error.code, 'code', -32601)),
    );
    await link.client.request('session.list', hermesGatewaySessionListParams(legacy: true));
    await link.client.request('session.resume', hermesGatewaySessionResumeParams('stored-1', legacy: true));
    await link.client.request('session.create', hermesGatewaySessionCreateParams());
    await link.client.request('prompt.submit', hermesGatewayPromptSubmitParams('live-1', 'local test', legacy: true));

    final byMethod = {for (final frame in frames) frame['method']: frame['params']};
    expect(byMethod['session.list'], {'limit': 40});
    expect(byMethod['session.resume'], {'session_id': 'stored-1'});
    expect(byMethod['session.create'], {'source': 'tui'});
    expect((byMethod['prompt.submit'] as Map).keys.toSet(), {'session_id', 'text'});
  });

  test('password login discovers the provider, uses scoped cookies, then opens a ticketed socket', () async {
    String? websocketProtocolHeader;
    String? websocketOrigin;
    Map<String, String>? websocketQuery;
    server.listen((r) async {
      switch (r.uri.path) {
        case '/prefix/api/auth/providers':
          expect(r.method, 'GET');
          await _json(r, {
            'providers': [
              {'name': 'other', 'supports_password': false},
              {'name': 'basic', 'supports_password': true},
            ],
          });
        case '/prefix/auth/password-login':
          expect(r.method, 'POST');
          expect(jsonDecode(await utf8.decoder.bind(r).join()), {
            'provider': 'basic',
            'username': 'tester',
            'password': 'test password',
            'next': '/prefix/',
          });
          r.response.cookies.addAll([
            Cookie('session', 'fake')
              ..path = '/prefix'
              ..httpOnly = true,
            Cookie('ignored', 'other')..path = '/prefix-other',
            Cookie('elsewhere', 'other')
              ..domain = 'unrelated.example'
              ..path = '/',
          ]);
          await _json(r, {'ok': true, 'next': '/prefix/'});
        case '/prefix/api/auth/ws-ticket':
          expect(r.cookies.map((cookie) => cookie.name), ['session']);
          expect(r.headers.value('X-Hermes-Session-Token'), isNull);
          await _json(r, {'ticket': ticket});
        case '/prefix/api/ws':
          websocketProtocolHeader = r.headers.value('sec-websocket-protocol');
          websocketOrigin = r.headers.value('origin');
          websocketQuery = r.uri.queryParameters;
          expect(r.cookies, isEmpty);
          await _gateway(r);
        default:
          fail('Unexpected endpoint: ${r.uri.path}');
      }
    });
    final link = await HermesGatewayDirectLink.connect(
      address: '$origin/prefix',
      signIn: const HermesGatewayPassword('tester', 'test password'),
    );
    addTearDown(link.close);
    expect(await link.client.request('session.list'), {'sessions': []});
    expect(websocketQuery, isEmpty);
    expect(websocketOrigin, isNull);
    expect(websocketProtocolHeader?.split(',').map((value) => value.trim()), [
      'hermes-gateway-v1',
      'hermes-gateway-ticket.$ticket',
    ]);
  });

  test('token sign-in does not put the token in the WebSocket URL when ticket auth is unavailable', () async {
    final paths = <String>[];
    server.listen((r) async {
      paths.add('${r.method} ${r.uri.path}');
      if (r.uri.path == '/api/auth/ws-ticket') {
        r.response.statusCode = HttpStatus.notFound;
        await r.response.close();
      } else {
        fail('WebSocket fallback must not run');
      }
    });
    await expectLater(
      HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token)),
      throwsA(
        isA<HermesGatewayDirectException>().having(
          (error) => error.reason,
          'reason',
          HermesGatewayDirectFailure.endpointUnavailable,
        ),
      ),
    );
    expect(paths, ['POST /api/auth/ws-ticket']);
  });

  test('a rejected token never falls back and error text cannot expose credentials', () async {
    final paths = <String>[];
    server.listen((r) async {
      paths.add(r.uri.path);
      r.response.statusCode = HttpStatus.unauthorized;
      await _json(r, {'detail': token});
    });
    await expectLater(
      HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token)),
      throwsA(
        isA<HermesGatewayDirectException>()
            .having((e) => e.reason, 'reason', HermesGatewayDirectFailure.rejected)
            .having((e) => e.toString(), 'message', isNot(contains(token))),
      ),
    );
    expect(paths, ['/api/auth/ws-ticket']);
  });

  test('does not follow redirects during WebSocket upgrade or expose the ticket', () async {
    final paths = <String>[];
    server.listen((r) async {
      paths.add(r.uri.path);
      if (r.uri.path == '/api/auth/ws-ticket') {
        await _json(r, {'ticket': ticket});
      } else {
        r.response.statusCode = HttpStatus.movedTemporarily;
        r.response.headers.set(HttpHeaders.locationHeader, '$origin/untrusted');
        await r.response.close();
      }
    });
    await expectLater(
      HermesGatewayDirectLink.connect(address: origin, signIn: const HermesGatewaySessionToken(token)),
      throwsA(isA<HermesGatewayDirectException>().having((e) => e.toString(), 'message', isNot(contains(ticket)))),
    );
    expect(paths, ['/api/auth/ws-ticket', '/api/ws']);
  });
}

Future<void> _json(HttpRequest request, Map<String, Object?> value) async {
  request.response.headers.contentType = ContentType.json;
  request.response.write(jsonEncode(value));
  await request.response.close();
}

Future<void> _gateway(
  HttpRequest request, {
  List<Map<String, Object?>>? received,
  List<String>? methods,
  bool rejectRuntimeDescribe = false,
  bool rejectScopedList = false,
}) async {
  final socket = await WebSocketTransformer.upgrade(
    request,
    protocolSelector: (protocols) => protocols.contains('hermes-gateway-v1') ? 'hermes-gateway-v1' : protocols.first,
  );
  socket.add(
    jsonEncode({
      'jsonrpc': '2.0',
      'method': 'event',
      'params': {
        'type': 'gateway.ready',
        'payload': {'session_authority': true},
      },
    }),
  );
  socket.listen((message) {
    final rpc = Map<String, Object?>.from(jsonDecode(message as String) as Map);
    received?.add(rpc);
    methods?.add(rpc['method'] as String);
    if (rejectRuntimeDescribe && rpc['method'] == 'runtime.describe') {
      socket.add(
        jsonEncode({
          'jsonrpc': '2.0',
          'id': rpc['id'],
          'error': {'code': -32601, 'message': 'unknown method: runtime.describe'},
        }),
      );
      return;
    }
    if (rejectScopedList && rpc['method'] == 'session.list' && (rpc['params'] as Map).containsKey('scope')) {
      socket.add(
        jsonEncode({
          'jsonrpc': '2.0',
          'id': rpc['id'],
          'error': {
            'code': -32602,
            'message': 'Invalid params',
            'data': {'field': 'scope', 'reason': 'Extra inputs are not permitted'},
          },
        }),
      );
      return;
    }
    final result = switch (rpc['method']) {
      'runtime.describe' => {
        'session_create': {
          'sources': ['tui'],
        },
      },
      'session.list' => {'sessions': []},
      _ => {'ok': true},
    };
    socket.add(jsonEncode({'jsonrpc': '2.0', 'id': rpc['id'], 'result': result}));
  });
}
