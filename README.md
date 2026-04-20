# Quarkus Nacos（Config + Discovery）

用于在 Quarkus 3.x（建议 3.34.3+）快速接入 Nacos 配置中心与服务注册发现。

- **Config**：从 Nacos 拉取配置并注入 Quarkus 配置体系，支持配置热更新（运行时生效）
- **Discovery**：应用启动自动注册、关闭自动注销（支持 ephemeral/weight/metadata/cluster 等）

## 模块与坐标

| 模块 | 坐标 | 说明 |
|------|------|------|
| 配置中心 | `com.techlex.nacos:quarkus-nacos-config` | 从 Nacos 拉取配置，支持热更新 |
| 注册中心 | `com.techlex.nacos:quarkus-nacos-discovery` | 服务注册与发现 |

## 技术栈

- Quarkus：3.34.3+
- Nacos Client：2.3.2
- Java：17+

## 快速接入（Config）

### 1）引入依赖

```xml
<dependency>
  <groupId>com.techlex.nacos</groupId>
  <artifactId>quarkus-nacos-config</artifactId>
  <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2）application.properties 最小配置

```properties
quarkus.application.name=xxx-server

quarkus.nacos.server-addr=
quarkus.nacos.namespace=public
quarkus.nacos.username=
quarkus.nacos.password=
quarkus.nacos.context-path=/nacos

quarkus.nacos.config.enabled=true
quarkus.nacos.config.data-id=${quarkus.application.name}.yaml
quarkus.nacos.config.group=DEFAULT_GROUP
quarkus.nacos.config.type=yaml
quarkus.nacos.config.timeout-ms=5000
quarkus.nacos.config.ordinal=500
```

**配置说明：**

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `quarkus.nacos.config.enabled` | `false` | 必须显式开启 |
| `quarkus.nacos.config.data-id` | `quarkus.application.name` | 未配置时取应用名，再没有则取 `application` |
| `quarkus.nacos.config.group` | `DEFAULT_GROUP` | 配置分组 |
| `quarkus.nacos.config.type` | `properties` | 配置格式：`properties` 或 `yaml` |
| `quarkus.nacos.config.timeout-ms` | `200` | Nacos 拉取配置超时，建议至少 5000（网络波动时 200 很容易超时） |
| `quarkus.nacos.config.ordinal` | `500` | 配置源优先级，数值越大优先级越高 |

### 3）application.yaml（可选）

业务工程需要额外引入：

```xml
<dependency>
  <groupId>io.quarkus</groupId>
  <artifactId>quarkus-config-yaml</artifactId>
</dependency>
```

推荐写法（避免使用 `nacos.server` 这种带点 key 导致占位符不生效）：

```yaml
nacos:
  server: x.x.x.x:8848
  namespace: public
  username: ""
  password: ""

quarkus:
  application:
    name: ovoaps-server
  nacos:
    server-addr: ${nacos.server}
    namespace: ${nacos.namespace}
    username: ${nacos.username}
    password: ${nacos.password}
    context-path: /nacos
    config:
      enabled: true
      data-id: ${quarkus.application.name}.yaml
      group: DEFAULT_GROUP
      type: yaml
      timeout-ms: 5000
      ordinal: 500
```

### 4）在代码里读取配置

```java
@ApplicationScoped
public class DemoConfigPrinter {
  @ConfigProperty(name = "quarkus.application.name")
  String appName;
}
```

### 5）配置热更新

Config 模块内置了 Nacos 配置监听器，当 Nacos 端的配置发生变化时，会自动更新本地配置缓存，无需重启应用。

## 快速接入（Discovery）

### 1）引入依赖

```xml
<dependency>
  <groupId>com.techlex.nacos</groupId>
  <artifactId>quarkus-nacos-discovery</artifactId>
  <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2）application.properties 最小配置

```properties
quarkus.http.port=8080

quarkus.nacos.server-addr=
quarkus.nacos.namespace=public
quarkus.nacos.username=
quarkus.nacos.password=
quarkus.nacos.context-path=/nacos

quarkus.nacos.discovery.enabled=true
quarkus.nacos.discovery.server-addr=${quarkus.nacos.server-addr}
quarkus.nacos.discovery.service-name=${quarkus.application.name}
quarkus.nacos.discovery.group=DEFAULT_GROUP
quarkus.nacos.discovery.cluster-name=DEFAULT
quarkus.nacos.discovery.port=${quarkus.http.port}

quarkus.nacos.discovery.ephemeral=true
quarkus.nacos.discovery.weight=1.0
quarkus.nacos.discovery.metadata=version=1.0,tag=oyjg
```

**配置说明：**

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `quarkus.nacos.discovery.enabled` | `false` | 必须显式开启 |
| `quarkus.nacos.discovery.service-name` | 无 | 服务名称，未配置则跳过注册 |
| `quarkus.nacos.discovery.server-addr` | `127.0.0.1:8848` | Nacos 服务器地址 |
| `quarkus.nacos.discovery.group` | `DEFAULT_GROUP` | 服务分组 |
| `quarkus.nacos.discovery.cluster-name` | 无 | 集群名称（也支持 `cluster` / `clusterName` 键名） |
| `quarkus.nacos.discovery.ip` | 自动获取 | 本机 IP，未配置时自动获取本机 IPv4（排除 127.0.0.1） |
| `quarkus.nacos.discovery.port` | `8080` | 服务端口 |
| `quarkus.nacos.discovery.ephemeral` | `true` | 是否临时实例 |
| `quarkus.nacos.discovery.weight` | `1.0` | 权重 |
| `quarkus.nacos.discovery.metadata` | 无 | 元数据，格式：`key1=value1,key2=value2` |

### 3）服务注册生命周期

Discovery 开启后：
- **启动时**：自动向 Nacos 注册服务实例
- **关闭时**：自动从 Nacos 注销服务实例

### 4）在代码中使用服务发现

```java
@Inject
NacosDiscoveryClient discoveryClient;

public void findService() {
    // 获取一个健康的服务实例
    Instance instance = discoveryClient.getOneHealthyInstance("my-service");
    String ip = instance.getIp();
    int port = instance.getPort();
    Map<String, String> metadata = instance.getMetadata();
    // 使用服务实例进行调用
}
```

## 常见问题（Troubleshooting）

### 1）YAML 配置不生效 / 占位符未替换

- 确认业务工程已引入 `io.quarkus:quarkus-config-yaml`
- 避免使用 `nacos.server: ...` 这种带点 key，推荐改为层级结构：
  - `nacos: { server: ... }`

### 2）403 authorization failed

- 确认 `username/password` 正确且在 Nacos 上对目标 `dataId/group/namespace` 具备读取权限
- 如果 Nacos 控制台路径是 `/nacos`，建议配置 `quarkus.nacos.context-path=/nacos`

### 3）gRPC 9848 连接失败 / timeout

- Nacos 2.x 客户端会使用 gRPC 通道，除 8848 外通常还需要放通 9848/9849（视部署而定）
- 优先把 `quarkus.nacos.config.timeout-ms` 调大（例如 5000/10000）再排查网络与端口

### 4）config data not exist

- Nacos 端不存在对应配置：请核对 `data-id/group/namespace` 三元组是否一致
- `data-id` 如果在 Nacos 中是 `xxx.yaml`，这里也必须写 `xxx.yaml`（不会自动补后缀）

### 5）服务注册失败

- 确认 `quarkus.nacos.discovery.service-name` 已配置
- 确认 Nacos 服务器地址和端口正确
- 检查网络连接和防火墙设置

## 高级特性

### 系统属性优先

Config 和 Discovery 模块都支持通过系统属性 `nacos.serverAddr` 优先指定 Nacos 服务器地址：

```bash
java -Dnacos.serverAddr=x.x.x.x:8848 -jar your-app.jar
```

### 配置源优先级

通过 `quarkus.nacos.config.ordinal` 可以控制 Nacos 配置源在 Quarkus 配置体系中的优先级（默认 500）。数值越大，优先级越高。

### 元数据解析

Discovery 模块支持通过 `quarkus.nacos.discovery.metadata` 配置服务元数据，格式为 `key1=value1,key2=value2`，会自动解析为 Map 结构。

## 参考

- Nacos：https://nacos.io
- Quarkus：https://github.com/quarkusio/quarkus
- quarkus-nacos-config https://github.com/kekingcn/quarkus-nacos-config
