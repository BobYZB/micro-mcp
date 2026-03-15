# micro-mcp 环境配置指南

## 当前状态

✅ 已完成：
- Gradle 多模块项目结构（14 个子模块）
- 所有 `build.gradle` 配置文件
- `settings.gradle` 根配置
- 所有模块的 `src/main/java` 和 `src/test/java` 目录结构
- SPI 服务注册文件（META-INF/services）

⚠️ 待完成：
- Gradle Wrapper 环境配置

---

## 需要手动执行的配置

### 1. 安装 Gradle（如果系统未安装）

**选项 A - 使用 Homebrew（推荐）**:
```bash
brew install gradle
```

**选项 B - 使用 SDKMAN**:
```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install gradle 8.7
```

### 2. 生成 Gradle Wrapper

在项目根目录执行：
```bash
cd /Users/bob/conductor/workspaces/micro-mcp
gradle wrapper --gradle-version 8.7
```

这将生成：
- `gradlew`（Unix 启动脚本）
- `gradlew.bat`（Windows 启动脚本）
- `gradle/wrapper/gradle-wrapper.jar`（核心 JAR）
- `gradle/wrapper/gradle-wrapper.properties`（已存在，会被覆盖）

### 3. 验证项目结构

```bash
./gradlew projects
```

预期输出应包含 14 个子模块：
```
Root project 'micro-mcp'
+--- Project ':micro-mcp-adapter-api'
+--- Project ':micro-mcp-adapter-rest'
+--- Project ':micro-mcp-config'
+--- Project ':micro-mcp-core'
+--- Project ':micro-mcp-protocol'
+--- Project ':micro-mcp-scanner'
+--- Project ':micro-mcp-security'
+--- Project ':micro-mcp-server'
+--- Project ':micro-mcp-sdk'
+--- Project ':micro-mcp-standalone'
+--- Project ':micro-mcp-transport-api'
+--- Project ':micro-mcp-transport-sse'
+--- Project ':micro-mcp-transport-stdio'
+--- Project ':micro-mcp-transport-websocket'
```

### 4. 测试编译（跳过测试）

```bash
./gradlew build -x test
```

预期结果：
- 所有模块编译通过（当前为空骨架，应该成功）
- 生成 `build/` 目录

---

## 可选配置

### 配置 Gradle 国内镜像（加速依赖下载）

编辑 `~/.gradle/init.gradle`（如不存在则创建）：
```groovy
allprojects {
    repositories {
        maven { url 'https://maven.aliyun.com/repository/public/' }
        maven { url 'https://maven.aliyun.com/repository/central' }
        mavenCentral()
    }
}
```

### IDE 导入项目

**IntelliJ IDEA**:
1. File → Open → 选择项目根目录
2. 选择 "Import Gradle project"
3. 等待索引完成

**VS Code**:
1. 安装 "Extension Pack for Java"
2. 打开项目文件夹
3. 自动识别 Gradle 项目

---

## 下一步

完成上述配置后，执行以下命令确认任务 #1 完成：
```bash
./gradlew build -x test
```

如果输出 `BUILD SUCCESSFUL`，则任务 #1（初始化 Gradle 多模块项目结构）验收通过。
