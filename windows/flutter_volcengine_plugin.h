#ifndef FLUTTER_PLUGIN_FLUTTER_VOLCENGINE_PLUGIN_H_
#define FLUTTER_PLUGIN_FLUTTER_VOLCENGINE_PLUGIN_H_

#include <flutter/method_channel.h>
#include <flutter/plugin_registrar_windows.h>

#include <memory>

namespace flutter_volcengine_plugin {

class FlutterVolcenginePlugin : public flutter::Plugin {
 public:
  static void RegisterWithRegistrar(flutter::PluginRegistrarWindows *registrar);

  FlutterVolcenginePlugin();

  virtual ~FlutterVolcenginePlugin();

  // Disallow copy and assign.
  FlutterVolcenginePlugin(const FlutterVolcenginePlugin&) = delete;
  FlutterVolcenginePlugin& operator=(const FlutterVolcenginePlugin&) = delete;

  // Called when a method is called on this plugin's channel from Dart.
  void HandleMethodCall(
      const flutter::MethodCall<flutter::EncodableValue> &method_call,
      std::unique_ptr<flutter::MethodResult<flutter::EncodableValue>> result);
};

}  // namespace flutter_volcengine_plugin

#endif  // FLUTTER_PLUGIN_FLUTTER_VOLCENGINE_PLUGIN_H_
