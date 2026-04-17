import 'package:plugin_platform_interface/plugin_platform_interface.dart';

import 'flutter_volcengine_plugin.dart';
import 'flutter_volcengine_plugin_method_channel.dart';

abstract class FlutterVolcenginePluginPlatform extends PlatformInterface {
  /// Constructs a FlutterVolcenginePluginPlatform.
  FlutterVolcenginePluginPlatform() : super(token: _token);

  static final Object _token = Object();

  static FlutterVolcenginePluginPlatform _instance = MethodChannelFlutterVolcenginePlugin();

  /// The default instance of [FlutterVolcenginePluginPlatform] to use.
  ///
  /// Defaults to [MethodChannelFlutterVolcenginePlugin].
  static FlutterVolcenginePluginPlatform get instance => _instance;

  /// Platform-specific implementations should set this with their own
  /// platform-specific class that extends [FlutterVolcenginePluginPlatform] when
  /// they register themselves.
  static set instance(FlutterVolcenginePluginPlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }

  Future<String?> getPlatformVersion() {
    throw UnimplementedError('getPlatformVersion() has not been implemented.');
  }

  Future<void> configure(VolcengineAsrConfig config) {
    throw UnimplementedError('configure() has not been implemented.');
  }

  Future<void> startListening([VolcengineAsrConfig? config]) {
    throw UnimplementedError('startListening() has not been implemented.');
  }

  Future<void> stopListening() {
    throw UnimplementedError('stopListening() has not been implemented.');
  }

  Future<void> cancelListening() {
    throw UnimplementedError('cancelListening() has not been implemented.');
  }

  Stream<VolcengineAsrResult> recognizeStream(VolcengineAsrConfig config) {
    throw UnimplementedError('recognizeStream() has not been implemented.');
  }
}
