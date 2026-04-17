import 'flutter_volcengine_plugin_platform_interface.dart';

class VolcengineAsrConfig {
  const VolcengineAsrConfig({
    required this.appId,
    required this.token,
    required this.cluster,
  });

  final String appId;
  final String token;
  final String cluster;

  Map<String, Object?> toMap() {
    return <String, Object?>{
      'appId': appId,
      'token': token,
      'cluster': cluster,
    };
  }
}

class VolcengineAsrResult {
  const VolcengineAsrResult({
    required this.text,
    required this.isFinal,
    required this.raw,
    required this.eventType,
    this.status,
  });

  final String text;
  final bool isFinal;
  final Map<Object?, Object?> raw;
  final String eventType;
  final String? status;

  bool get isRecognitionResult => eventType == 'result';
  bool get isStatusEvent => eventType == 'status';

  factory VolcengineAsrResult.fromMap(Map<Object?, Object?> map) {
    final status = map['status'] as String?;
    return VolcengineAsrResult(
      text: (map['text'] as String?) ?? '',
      isFinal: (map['isFinal'] as bool?) ?? false,
      raw: map,
      eventType: (map['eventType'] as String?) ?? (status == null ? 'result' : 'status'),
      status: status,
    );
  }
}

class FlutterVolcenginePlugin {
  const FlutterVolcenginePlugin();

  Stream<VolcengineAsrResult> recognizeStream(VolcengineAsrConfig config) {
    return FlutterVolcenginePluginPlatform.instance.recognizeStream(config);
  }

  Future<void> configure(VolcengineAsrConfig config) {
    return FlutterVolcenginePluginPlatform.instance.configure(config);
  }

  Future<void> startListening([VolcengineAsrConfig? config]) {
    return FlutterVolcenginePluginPlatform.instance.startListening(config);
  }

  Future<void> stopListening() {
    return FlutterVolcenginePluginPlatform.instance.stopListening();
  }

  Future<void> cancelListening() {
    return FlutterVolcenginePluginPlatform.instance.cancelListening();
  }

  Future<String?> getPlatformVersion() {
    return FlutterVolcenginePluginPlatform.instance.getPlatformVersion();
  }
}
