// In order to *not* need this ignore, consider extracting the "web" version
// of your plugin as a separate package, instead of inlining it in the same
// package as the core of your plugin.
// ignore: avoid_web_libraries_in_flutter

import 'package:flutter/services.dart';
import 'package:flutter_web_plugins/flutter_web_plugins.dart';
import 'package:web/web.dart' as web;

import 'flutter_volcengine_plugin.dart';
import 'flutter_volcengine_plugin_platform_interface.dart';

/// A web implementation of the FlutterVolcenginePluginPlatform of the FlutterVolcenginePlugin plugin.
class FlutterVolcenginePluginWeb extends FlutterVolcenginePluginPlatform {
  /// Constructs a FlutterVolcenginePluginWeb
  FlutterVolcenginePluginWeb();

  static void registerWith(Registrar registrar) {
    FlutterVolcenginePluginPlatform.instance = FlutterVolcenginePluginWeb();
  }

  /// Returns a [String] containing the version of the platform.
  @override
  Future<String?> getPlatformVersion() async {
    final version = web.window.navigator.userAgent;
    return version;
  }

  @override
  Future<void> configure(VolcengineAsrConfig config) async {
    throw PlatformException(
      code: 'unsupported_platform',
      message: 'Volcengine ASR is currently implemented only on Android.',
    );
  }

  @override
  Future<void> startListening([VolcengineAsrConfig? config]) async {
    throw PlatformException(
      code: 'unsupported_platform',
      message: 'Volcengine ASR is currently implemented only on Android.',
    );
  }

  @override
  Future<void> stopListening() async {
    throw PlatformException(
      code: 'unsupported_platform',
      message: 'Volcengine ASR is currently implemented only on Android.',
    );
  }

  @override
  Future<void> cancelListening() async {
    throw PlatformException(
      code: 'unsupported_platform',
      message: 'Volcengine ASR is currently implemented only on Android.',
    );
  }

  @override
  Stream<VolcengineAsrResult> recognizeStream(VolcengineAsrConfig config) {
    return Stream.error(
      PlatformException(
        code: 'unsupported_platform',
        message: 'Volcengine ASR is currently implemented only on Android.',
      ),
    );
  }
}
