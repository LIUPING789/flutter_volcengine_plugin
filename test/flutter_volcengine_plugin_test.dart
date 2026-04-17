import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_volcengine_plugin/flutter_volcengine_plugin.dart';
import 'package:flutter_volcengine_plugin/flutter_volcengine_plugin_method_channel.dart';
import 'package:flutter_volcengine_plugin/flutter_volcengine_plugin_platform_interface.dart';
import 'package:plugin_platform_interface/plugin_platform_interface.dart';

class MockFlutterVolcenginePluginPlatform
    with MockPlatformInterfaceMixin
    implements FlutterVolcenginePluginPlatform {
  @override
  Future<void> cancelListening() async {}

  @override
  Future<void> configure(VolcengineAsrConfig config) async {}

  @override
  Future<String?> getPlatformVersion() => Future.value('42');

  @override
  Stream<VolcengineAsrResult> recognizeStream(VolcengineAsrConfig config) {
    return const Stream<VolcengineAsrResult>.empty();
  }

  @override
  Future<void> startListening([VolcengineAsrConfig? config]) async {}

  @override
  Future<void> stopListening() async {}
}

void main() {
  final FlutterVolcenginePluginPlatform initialPlatform =
      FlutterVolcenginePluginPlatform.instance;

  test('$MethodChannelFlutterVolcenginePlugin is the default instance', () {
    expect(initialPlatform, isInstanceOf<MethodChannelFlutterVolcenginePlugin>());
  });

  test('getPlatformVersion', () async {
    final flutterVolcenginePlugin = FlutterVolcenginePlugin();
    final fakePlatform = MockFlutterVolcenginePluginPlatform();
    FlutterVolcenginePluginPlatform.instance = fakePlatform;

    expect(await flutterVolcenginePlugin.getPlatformVersion(), '42');
  });

  test('config to map', () {
    const config = VolcengineAsrConfig(
      appId: 'appId',
      token: 'token',
      cluster: 'cluster',
    );

    expect(config.toMap(), {
      'appId': 'appId',
      'token': 'token',
      'cluster': 'cluster',
    });
  });
}
