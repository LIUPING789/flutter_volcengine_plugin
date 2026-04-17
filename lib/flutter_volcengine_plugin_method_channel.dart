import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import 'flutter_volcengine_plugin.dart';
import 'flutter_volcengine_plugin_platform_interface.dart';

/// An implementation of [FlutterVolcenginePluginPlatform] that uses method channels.
class MethodChannelFlutterVolcenginePlugin extends FlutterVolcenginePluginPlatform {
  /// The method channel used to interact with the native platform.
  @visibleForTesting
  final methodChannel = const MethodChannel('flutter_volcengine_plugin/methods');

  @visibleForTesting
  final eventChannel = const EventChannel('flutter_volcengine_plugin/events');

  @override
  Future<String?> getPlatformVersion() async {
    final version = await methodChannel.invokeMethod<String>(
      'getPlatformVersion',
    );
    return version;
  }

  @override
  Future<void> configure(VolcengineAsrConfig config) {
    return methodChannel.invokeMethod<void>('configure', config.toMap());
  }

  @override
  Future<void> startListening([VolcengineAsrConfig? config]) {
    return methodChannel.invokeMethod<void>('startListening', config?.toMap());
  }

  @override
  Future<void> stopListening() {
    return methodChannel.invokeMethod<void>('stopListening');
  }

  @override
  Future<void> cancelListening() {
    return methodChannel.invokeMethod<void>('cancelListening');
  }

  @override
  Stream<VolcengineAsrResult> recognizeStream(VolcengineAsrConfig config) {
    return eventChannel
        .receiveBroadcastStream(config.toMap())
        .map((dynamic event) => VolcengineAsrResult.fromMap(_asMap(event)));
  }

  static Map<Object?, Object?> _asMap(dynamic value) {
    if (value is Map<Object?, Object?>) {
      return value;
    }
    throw PlatformException(
      code: 'invalid_event',
      message: 'Expected map event but got ${value.runtimeType}.',
    );
  }
}
