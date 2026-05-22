## 修改记录

增加一个FileProvider将所有主题下的文件暴露出去
主题作为顶级的虚拟文件夹。

### 修改时间
2026-05-20

### 修改内容

#### 1. 创建 `file_paths.xml`
- 路径: `app/src/main/res/xml/file_paths.xml`
- 配置虚拟文件系统根路径 `themes/`

#### 2. 创建 `ThemeFileProvider.kt`
- 路径: `app/src/main/java/com/example/mediathememanager/provider/ThemeFileProvider.kt`
- 功能:
  - 处理虚拟路径映射
  - 提供文件查询、元数据返回
  - 提供文件打开（ParcelFileDescriptor）
  - MIME 类型自动识别
- Authority: `com.example.mediathememanager.fileprovider`

#### 3. 创建 `ThemeFileAccess.kt`
- 路径: `app/src/main/java/com/example/mediathememanager/provider/ThemeFileAccess.kt`
- 工具类，提供便捷方法:
  - `getThemeRootUri(themeId)` - 获取主题根目录 URI
  - `getAllThemesUri()` - 获取所有主题根目录 URI
  - `getNodeUri(node, context)` - 获取节点文件 URI
  - `getThemeFileUris(context, themeId)` - 获取主题下所有文件 URI
  - `generateShareUri(themeId, relativePath)` - 生成分享 URI

#### 4. 更新 `AndroidManifest.xml`
- 注册 ThemeFileProvider
- 配置 grantUriPermissions 允许 URI 权限授予

### 虚拟 URI 格式
```
content://com.example.mediathememanager.fileprovider/themes/{themeId}/{folder}/{filename}
```

### 使用示例
```kotlin
// 获取主题根目录 URI
val themeRootUri = ThemeFileAccess.getThemeRootUri(themeId)

// 获取所有主题列表
val themesUri = ThemeFileAccess.getAllThemesUri()

// 生成文件分享 URI
val shareUri = ThemeFileAccess.generateShareUri(themeId, "images/photo.jpg")
```
