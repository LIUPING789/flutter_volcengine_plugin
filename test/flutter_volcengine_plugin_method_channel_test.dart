import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_volcengine_plugin/flutter_volcengine_plugin.dart';
import 'package:flutter_volcengine_plugin/flutter_volcengine_plugin_method_channel.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  final platform = MethodChannelFlutterVolcenginePlugin();
  const MethodChannel channel = MethodChannel('flutter_volcengine_plugin/methods');

  setUp(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (MethodCall methodCall) async {
          switch (methodCall.method) {
            case 'getPlatformVersion':
              return '42';
            default:
              return null;
          }
        });
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  test('getPlatformVersion', () async {
    expect(await platform.getPlatformVersion(), '42');
  });

  test('configure invokes native method', () async {
    await platform.configure(
      const VolcengineAsrConfig(
        appId: 'appId',
        token: 'token',
        cluster: 'cluster',
      ),
    );
  });
}
