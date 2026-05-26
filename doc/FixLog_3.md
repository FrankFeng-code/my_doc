## 修改记录

### 一、FileProvider 暴露主题文件 (2026-05-20)

增加一个FileProvider将所有主题下的文件暴露出去，主题作为顶级的虚拟文件夹。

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

---

### 二、统一文件选择器页面 (2026-05-22)

将主题选择和文件夹选择合并为一个页面，主题作为顶级虚拟文件夹。

#### 修改文件清单

| 文件 | 操作 | 说明 |
|------|------|------|
| `Dao.kt` | 修改 | 添加 `getThemeByName`、`getFolderByName` 查询 |
| `ThemeRepository.kt` | 修改 | 添加 `isThemeNameDuplicate`、`isFolderNameDuplicate` |
| `ThemeViewModel.kt` | 修改 | 添加 `PickerMode`、picker 状态管理、重名校验方法 |
| `Screen.kt` | 修改 | 添加 `ThemeFilePicker` 路由 |
| `Selectors.kt` | 修改 | 删除 `ThemeSelectionDialog`、`FolderSelectionDialog`，保留 `FolderItem`、`buildFolderItems` |
| `ThemeFilePickerScreen.kt` | **新增** | 统一文件选择器页面 |
| `AppNavigation.kt` | 修改 | 替换 Dialog 调用为页面导航，移除废弃状态变量 |

#### 页面结构
```
┌─ 新建主题 (入口)
├─ 主题A (可展开)
│   ├─ 根目录 (可选择)
│   ├─ 新建文件夹 (入口)
│   ├─ 文件夹1 (可展开)
│   │   ├─ 新建文件夹 (入口)
│   │   └─ 子文件夹...
│   └─ 文件夹2 ...
├─ 主题B (可展开)
└─ ...
```

#### 重名校验
- 新建主题：与已有主题名（忽略大小写）对比，重名时输入框变红提示
- 新建文件夹：与同级父节点下的文件夹名对比，重名时输入框变红提示

#### Picker 使用方式
```kotlin
// 移动文件场景
viewModel.preparePickerForMove(node)
navController.navigate(Screen.ThemeFilePicker.route)

// 分享文件场景
viewModel.preparePickerForShare(uri, type)
navController.navigate(Screen.ThemeFilePicker.route)
```
