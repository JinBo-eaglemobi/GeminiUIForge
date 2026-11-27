package com.uiforge.ui.uistudio.model

import com.uiforge.utils.AppLogger
import java.io.File
import java.net.JarURLConnection

/**
 * JVM 平台内置 UI 模板资源加载器：
 * 直接扫描 classpath 下 `templates/builtin_ui/{packageKey}/pages/` 与 `assets/`（兼容开发目录与打包 JAR）。
 */
actual object BuiltInTemplateResourceLoader {

    private const val TAG = "BuiltInTemplateResourceLoader"

    actual fun loadPageJsons(packageKey: String): Map<String, String> {
        val dirPath = "templates/builtin_ui/$packageKey/pages"
        val entries = scanResourceDirectory(dirPath) { name ->
            name.endsWith(".json", ignoreCase = true)
        }
        return entries.mapKeys { (fileName, _) ->
            fileName.removeSuffix(".json")
        }.mapValues { (_, bytes) ->
            bytes.toString(Charsets.UTF_8)
        }
    }

    actual fun loadAssetBytes(packageKey: String): Map<String, ByteArray> {
        val dirPath = "templates/builtin_ui/$packageKey/assets"
        return scanResourceDirectory(dirPath) { name ->
            !name.startsWith(".")
        }
    }

    private fun scanResourceDirectory(
        dirPath: String,
        filter: (String) -> Boolean
    ): Map<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        val classLoader = BuiltInTemplateResourceLoader::class.java.classLoader ?: return result
        try {
            val urls = classLoader.getResources(dirPath)
            while (urls.hasMoreElements()) {
                val url = urls.nextElement()
                when (url.protocol) {
                    "file" -> {
                        val dir = File(url.toURI())
                        if (dir.isDirectory) {
                            dir.listFiles()
                                ?.filter { it.isFile && filter(it.name) }
                                ?.sortedBy { it.name }
                                ?.forEach { file ->
                                    result.putIfAbsent(file.name, file.readBytes())
                                }
                        }
                    }
                    "jar" -> {
                        val conn = url.openConnection() as? JarURLConnection ?: continue
                        val jar = conn.jarFile
                        val prefix = if (dirPath.endsWith("/")) dirPath else "$dirPath/"
                        jar.entries().asSequence()
                            .filter { entry ->
                                !entry.isDirectory &&
                                    entry.name.startsWith(prefix) &&
                                    !entry.name.removePrefix(prefix).contains("/")
                            }
                            .sortedBy { it.name }
                            .forEach { entry ->
                                val fileName = entry.name.removePrefix(prefix)
                                if (filter(fileName) && !result.containsKey(fileName)) {
                                    jar.getInputStream(entry).use { input ->
                                        result[fileName] = input.readBytes()
                                    }
                                }
                            }
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "扫描内置模板资源目录失败: $dirPath", e)
        }
        return result
    }
}
