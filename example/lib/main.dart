import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_volcengine_plugin/flutter_volcengine_plugin.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatefulWidget {
  const MyApp({super.key});

  @override
  State<MyApp> createState() => _MyAppState();
}

class _MyAppState extends State<MyApp> {
  static const _defaultConfig = VolcengineAsrConfig(
    appId: '4050419672',
    token: 'Bearer;tDAtgD5Ghm2hdOeGHUbt9jO-EJqfSaMV',
    cluster: 'volcengine_input_common',
  );

  final _plugin = const FlutterVolcenginePlugin();

  StreamSubscription<VolcengineAsrResult>? _subscription;
  bool _isHoldingToTalk = false;
  String _status = '未开始';
  String _recognizedText = '';
  String _rawMessage = '';

  Future<void> _startRecognition() async {
    if (_isHoldingToTalk) return;
    try {
      await _plugin.configure(_defaultConfig);
      await _subscription?.cancel();
      _subscription = _plugin.recognizeStream(_defaultConfig).listen(
        (result) {
          if (!mounted) return;
          setState(() {
            _rawMessage = result.raw.toString();
            if (result.isStatusEvent) {
              _status = '状态事件: ${result.status}';
              return;
            }
            _status = result.isFinal ? '识别完成' : '识别中';
            _recognizedText = result.text;
          });
        },
        onError: (Object error) {
          if (!mounted) return;
          setState(() {
            _status = '识别失败: $error';
            _isHoldingToTalk = false;
          });
        },
      );
      await _plugin.startListening();
      if (!mounted) return;
      setState(() {
        _isHoldingToTalk = true;
        _recognizedText = '';
        _rawMessage = '';
        _status = '按住说话中，松开后结束识别';
      });
    } on PlatformException catch (error) {
      if (!mounted) return;
      setState(() {
        _status = '调用失败: ${error.message}';
        _isHoldingToTalk = false;
      });
    }
  }

  Future<void> _stopRecognition() async {
    if (!_isHoldingToTalk) return;
    await _plugin.stopListening();
    if (!mounted) return;
    setState(() {
      _isHoldingToTalk = false;
      _status = '已松开，等待识别结果';
    });
  }

  @override
  void dispose() {
    _subscription?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      home: Scaffold(
        appBar: AppBar(title: const Text('Volcengine ASR Plugin Example')),
        body: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('请先把 APPID / TOKEN / ASR_DEFAULT_CLUSTER 改成你的真实值。'),
              const SizedBox(height: 12),
              Text('状态：$_status'),
              const SizedBox(height: 12),
              Text('识别结果：$_recognizedText'),
              const SizedBox(height: 12),
              Expanded(
                child: SingleChildScrollView(
                  child: Text('原始事件：$_rawMessage'),
                ),
              ),
              const SizedBox(height: 24),
              Wrap(
                spacing: 12,
                children: [
                  GestureDetector(
                    behavior: HitTestBehavior.opaque,
                    onLongPressStart: (_) => _startRecognition(),
                    onLongPressEnd: (_) => _stopRecognition(),
                    onLongPressCancel: _stopRecognition,
                    child: DecoratedBox(
                      decoration: BoxDecoration(
                        color: _isHoldingToTalk
                            ? Theme.of(context).colorScheme.primary
                            : Theme.of(context).colorScheme.primaryContainer,
                        borderRadius: BorderRadius.circular(24),
                      ),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 20,
                          vertical: 12,
                        ),
                        child: Text(
                          _isHoldingToTalk ? '松开结束识别' : '长按开始识别',
                          style: TextStyle(
                            color: Theme.of(context).colorScheme.onPrimaryContainer,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ),
                    ),
                  ),
                  OutlinedButton(
                    onPressed: _isHoldingToTalk ? _stopRecognition : null,
                    child: const Text('停止识别'),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              const Text('操作方式：长按“开始识别”按钮说话，松开按钮后自动停止并返回结果。'),
            ],
          ),
        ),
      ),
    );
  }
}
