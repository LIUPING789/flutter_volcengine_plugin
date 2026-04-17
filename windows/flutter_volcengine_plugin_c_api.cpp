#include "include/flutter_volcengine_plugin/flutter_volcengine_plugin_c_api.h"

#include <flutter/plugin_registrar_windows.h>

#include "flutter_volcengine_plugin.h"

void FlutterVolcenginePluginCApiRegisterWithRegistrar(
    FlutterDesktopPluginRegistrarRef registrar) {
  flutter_volcengine_plugin::FlutterVolcenginePlugin::RegisterWithRegistrar(
      flutter::PluginRegistrarManager::GetInstance()
          ->GetRegistrar<flutter::PluginRegistrarWindows>(registrar));
}
