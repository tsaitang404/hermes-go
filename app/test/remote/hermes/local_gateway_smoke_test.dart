import 'dart:convert';
import 'dart:io';

import 'package:dsh_app/remote/hermes/hermes_gateway_client.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('local Hermes Gateway app client can read runtime and stored sessions', () async {
    final attached = await Process.run('hermes', ['gateway', 'attach', '--json'], runInShell: false);
    if (attached.exitCode != 0) throw StateError('local gateway attach failed (${attached.exitCode})');
    final attach = HermesGatewayAttach.fromJson(jsonDecode(attached.stdout as String));
    final socket = await WebSocket.connect(
      attach.url.toString(),
      protocols: attach.protocols,
      compression: CompressionOptions.compressionOff,
    );
    final client = HermesGatewayClient(socket);
    client.serverRequests.listen((request) {
      client.failRequest(request.id, -32000, 'Local smoke test does not execute server requests.');
    });
    try {
      await client.ready.timeout(const Duration(seconds: 15));
      await client.request('runtime.describe').timeout(const Duration(seconds: 20));
      await client.request('session.list', hermesGatewaySessionListParams(legacy: false));
      stdout.writeln('runtime.describe=ok; session.list=ok');
    } finally {
      await client.close();
    }
  });

  test('local Hermes Gateway accepts the app client session and one-message flow', () async {
    final attached = await Process.run('hermes', ['gateway', 'attach', '--json'], runInShell: false);
    if (attached.exitCode != 0) throw StateError('local gateway attach failed (${attached.exitCode})');
    final attach = HermesGatewayAttach.fromJson(jsonDecode(attached.stdout as String));
    final socket = await WebSocket.connect(
      attach.url.toString(),
      protocols: attach.protocols,
      compression: CompressionOptions.compressionOff,
    );
    final client = HermesGatewayClient(socket);
    client.serverRequests.listen((request) {
      client.failRequest(request.id, -32000, 'Local smoke test does not execute server requests.');
    });

    String? liveId;
    String? storedId;
    String? subscriptionId;
    var stage = 'ready';
    Object? failure;
    try {
      await client.ready.timeout(const Duration(seconds: 15));
      stage = 'runtime.describe';
      final runtime = await client.request('runtime.describe').timeout(const Duration(seconds: 20));
      expect(runtime, isA<Map>());
      final createCapability = (runtime as Map)['session_create'];
      final sources = createCapability is Map ? createCapability['sources'] : null;
      expect(sources, contains('tui'));
      // Read the store without logging row contents or identifiers.
      stage = 'session.list';
      final listing = await client.request('session.list', hermesGatewaySessionListParams(legacy: false));
      expect(listing, isA<Map>());
      stdout.writeln('runtime.describe=ok; session.list=ok');

      stage = 'session.create';
      final createdRaw = await client.request('session.create', hermesGatewaySessionCreateParams());
      expect(createdRaw, isA<Map>());
      final created = Map<String, Object?>.from(createdRaw as Map);
      liveId = created['session_id'] is String ? created['session_id'] as String : null;
      storedId = created['stored_session_id'] is String ? created['stored_session_id'] as String : null;
      subscriptionId = hermesGatewaySubscriptionId(created);
      expect(liveId, isNotNull);
      expect(storedId, isNotNull);
      stdout.writeln('session.create=ok');

      final completion = client.events
          .firstWhere((event) => event.type == 'message.complete' && (event.sessionId == null || event.sessionId == liveId))
          .timeout(const Duration(seconds: 180));
      stage = 'prompt.submit';
      await client
          .request(
            'prompt.submit',
            hermesGatewayPromptSubmitParams(
              liveId!,
              'Reply with exactly OK. This is a local Gateway smoke test; do not use tools.',
            ),
          )
          .timeout(const Duration(seconds: 30));
      final event = await completion;
      stdout.writeln('prompt.submit=accepted; completion=${event.payload['status'] ?? 'received'}');
    } catch (error) {
      failure = error;
      final code = error is HermesGatewayRpcException ? error.code : null;
      final message = error is HermesGatewayRpcException ? error.message : '';
      final safeMessage = message
          .replaceAll(RegExp(r'(api[_ -]?key|token|password|secret)\s*[:=]\s*\S+', caseSensitive: false), r'$1=[redacted]')
          .replaceAll(RegExp(r'/home/\S+'), '[path]')
          .replaceAll(RegExp(r'\b[A-Fa-f0-9-]{32,}\b'), '[redacted]');
      stdout.writeln(
        'local_gateway_failure: stage=$stage; rpc_code=${code ?? 'none'}; type=${error.runtimeType}; message=${(safeMessage.length > 240 ? safeMessage.substring(0, 240) : safeMessage)}',
      );
    } finally {
      var runtimeClosed = false;
      if (liveId != null) {
        try {
          final closed = await client.request('session.close', {'session_id': liveId}).timeout(const Duration(seconds: 10));
          runtimeClosed = closed is Map && closed['closed'] == true;
        } catch (_) {}
      }
      if (!runtimeClosed && liveId != null && subscriptionId != null) {
        try {
          await client.request('session.detach', hermesGatewayDetachParams(liveId, subscriptionId)).timeout(const Duration(seconds: 10));
        } catch (_) {}
      }
      if (storedId != null) {
        try {
          var deleted = false;
          try {
            final deletion = await client.request('session.delete', {'session_id': storedId}).timeout(const Duration(seconds: 20));
            deleted = deletion is Map && deletion['deleted'] == storedId;
          } on HermesGatewayRpcException catch (error) {
            if (error.code != -32601) rethrow;
            final cleanup = await Process.run('hermes', ['sessions', 'delete', storedId, '--yes'], runInShell: false);
            deleted = cleanup.exitCode == 0 && (cleanup.stdout as String).contains('Deleted session');
          }
          stdout.writeln('created_test_session_cleanup=${deleted ? 'deleted' : 'not_confirmed'}');
          if (!deleted) failure ??= StateError('created test session cleanup was not confirmed');
        } catch (error) {
          stdout.writeln('created_test_session_cleanup_failed=${error.runtimeType}');
          failure ??= StateError('created test session cleanup failed (${error.runtimeType})');
        }
      }
      await client.close();
    }
    if (failure != null) throw StateError('local Gateway smoke failed (${failure.runtimeType})');
  }, skip: Platform.environment['HERMES_GATEWAY_STATEFUL_SMOKE'] == '1'
      ? false
      : 'requires HERMES_GATEWAY_STATEFUL_SMOKE=1 and explicit one-session/one-message authorization');
}
