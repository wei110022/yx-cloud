<div align="center">

# YX-Cloud — Microservice Low-Code Workflow Platform

**Spring Cloud Microservices · Flowable Workflow · Dynamic Form Engine · Multi-Tenancy · Collaborative Docs · Instant Messaging**

[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)
![Java](https://img.shields.io/badge/Java-17-orange.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.3-brightgreen.svg)
![Vue](https://img.shields.io/badge/Vue-3.5-42b883.svg)
![Version](https://img.shields.io/badge/version-3.6.7-blue.svg)

[中文](README.md) · [English](README_EN.md)

**Live Demo: [https://www.sxwzyx.com](https://www.sxwzyx.com)** &nbsp;|&nbsp; Test Account `admin` / `123456`

</div>

---

## Introduction

YX-Cloud is an enterprise-grade microservice development platform built on Spring Cloud + Vue 3. Beyond standard capabilities like RBAC, code generation, and scheduled tasks, it focuses on four core product lines:

- **Workflow**: Flowable 7 engine + visual BPMN designer + approval center (reject, jump, delegate, transfer, countersign, urge)
- **Form Engine**: drag-and-drop form designer, form-node binding, node-level field permissions & button control
- **Multi-Tenancy**: domain/header-based tenant identification, row-level data isolation, automatic tenant initialization
- **Collaboration**: OnlyOffice / Univer online documents, WebSocket instant messaging, notification center

Architecture follows the **service independence** principle: new services have zero dependency on the legacy common module; inter-service communication uses only gateway request headers and Feign.

> The "Features" section below lists implemented capabilities only. Planned items are in [Roadmap](#roadmap).

## Screenshots

> Place screenshots in `docs/images/`. File names match those referenced below.

| Dashboard | Approval Center |
| :---: | :---: |
| ![Dashboard](docs/images/dashboard.png) | ![Approval Center](docs/images/approval-center.png) |

| Flow Designer | Node Config |
| :---: | :---: |
| ![Flow Designer](docs/images/flow-designer.png) | ![Node Config](docs/images/node-config.png) |

| Form Designer | Process Tracking |
| :---: | :---: |
| ![Form Designer](docs/images/form-designer.png) | ![Process Tracking](docs/images/process-tracking.png) |

| Online Document | Instant Messaging |
| :---: | :---: |
| ![Online Document](docs/images/document.png) | ![Instant Messaging](docs/images/im.png) |

| Tenant Management | System Management |
| :---: | :---: |
| ![Tenant](docs/images/tenant.png) | ![System](docs/images/system.png) |

## Features

### Workflow & Approval

| Capability | Description |
| --- | --- |
| Flow Designer | bpmn-js based designer supporting user tasks, conditional branches, parallel/exclusive gateways, multi-instance countersign, listeners, script/service tasks |
| Node Config | Assignee (fixed / candidate users / candidate groups), due date, priority, form field permissions, button visibility |
| Process Operations | Start, approve, reject to previous, reject to initiator, free jump, delegate, transfer, add/remove countersigners, withdraw, delete instance |
| Approval Center | To-do / Done / Initiated / CC'd, card list + detail panel + approval timeline |
| Urge | Initiator can urge current approvers; urge messages pushed to notification center |
| Process Tracking | Instance viewer highlighting completed/active nodes with approval comments |

### Form Engine

- Drag-and-drop form designer covering input, select, date, upload, layout containers, etc.
- Independent form data storage (yx-form-engine), bound to process instances with field sync on node transition
- Node-level field permissions (editable / readonly / hidden) and button permissions
- Shared Renderer for form preview and process launch forms

### Multi-Tenancy

- Tenant identification: domain resolution + gateway injecting `X-Tenant-Id` header
- Data isolation: MyBatis-Plus tenant interceptor for row-level isolation; super admin has cross-tenant visibility
- Tenant initialization: auto-creates default role, menu grants, and initial admin account on creation
- Tenant lifecycle: disabled/expired tenants blocked at gateway; super admin (`tenant_id=0`) manages all tenants

### Collaboration

- **Online Documents**: OnlyOffice integration (Word/Excel/PPT collaborative editing) + Univer Sheets/Docs editor, folder management & sharing
- **Instant Messaging**: STOMP over WebSocket — 1-on-1 & group chat, unread count, read receipts, @mentions, message recall, message search, online status, group management (rename/notice/mute/transfer/members), moments (post/like/comment)
- **Notification Center**: approval passed, rejected, CC'd, urged, process ended, system announcements — unified inbox with real-time header bell

### Foundation

- RBAC: users, roles, menus, departments, posts, data scope permissions
- Monitoring: online users, operation logs, login logs, scheduled tasks, Spring Boot Admin
- Code Generation: Velocity template-based frontend+backend CRUD; also available as a Python CLI tool
- File Storage: MinIO object storage

## Architecture

```
                          ┌─────────────────┐
                          │   yx-cloud-ui   │  Vue3 + Vite + Element Plus
                          └────────┬────────┘
                                   │
                          ┌────────▼────────┐
                          │   yx-gateway    │  Gateway: auth / rate-limit / tenant / header injection
                          └────────┬────────┘
        ┌──────────┬───────────┬───┴────┬────────────┬───────────┬──────────┐
   ┌────▼────┐ ┌───▼────┐ ┌────▼─────┐ ┌▼─────────┐ ┌▼────────┐ ┌▼───────┐
   │ yx-auth │ │yx-system│ │ flowable │ │   form   │ │document │ │  yx-im │
   │  Auth   │ │ System  │ │  engine  │ │  engine  │ │  Docs   │ │   IM   │
   └─────────┘ └─────────┘ └────┬─────┘ └──────────┘ └─────────┘ └────────┘
                                │            ┌──────────────────┐
                                └───────────►│ flowable-design  │ Process modeler
                                             └──────────────────┘
   ─────────────────────────────────────────────────────────────────────────
     Nacos (registry/config) · Sentinel (rate-limit) · Redis · MySQL · MinIO · OnlyOffice
```

### Backend Stack

| Category | Technology | Version |
| --- | --- | --- |
| Framework | Spring Boot | 4.0.3 / 3.4.1 / 2.7.18 |
| Microservice | Spring Cloud + Alibaba | 2025.1.0 / 2025.1.0.0 |
| Registry & Config | Nacos | 2.x |
| Gateway | Spring Cloud Gateway (WebFlux) | — |
| Rate Limiting | Sentinel | — |
| ORM | MyBatis / MyBatis-Plus | 4.0.1 / 3.0.4 |
| Connection Pool | Druid + Dynamic Datasource | 1.2.28 / 4.5.0 |
| Cache | Redis | 6.0+ |
| Workflow | Flowable | 7.1.0 (engine) / 6.8.1 (designer) |
| Scheduling | Quartz | — |
| Object Storage | MinIO | 8.2.2 |
| API Docs | SpringDoc OpenAPI 3 | 3.0.2 |
| Monitoring | Spring Boot Admin | 4.0.2 |
| JSON | Fastjson2 | 2.0.61 |
| Auth | JWT (jjwt) | 0.9.1 |
| Online Docs | OnlyOffice Document Server | 8.x |

### Frontend Stack

| Category | Technology | Version |
| --- | --- | --- |
| Framework | Vue | 3.5.26 |
| Build Tool | Vite | 6.4.1 |
| Language | TypeScript | 5.6.3 |
| UI Library | Element Plus | 2.13.1 |
| State Management | Pinia | 3.0.4 |
| Router | Vue Router | 4.6.4 |
| HTTP Client | Axios | 1.13.2 |
| BPMN | bpmn-js + properties-panel | 17.11.1 |
| Spreadsheet/Doc | Univer | 0.25.0 |
| Charts | ECharts | 5.6.0 |
| WebSocket | @stomp/stompjs | 7.3.0 |

## Project Structure

```
yx-cloud/
├── yx-gateway/              # Gateway: routing, auth, captcha, tenant resolution (8080)
├── yx-auth/                 # Auth center: login, token issuing (9200)
├── yx-system/               # System: RBAC, code-gen, scheduler, files, monitoring (9201)
├── yx-common/               # Legacy shared module (not used by new services)
├── yx-flowable-engine/      # Workflow engine: process ops, approval center, notifications (9203)
├── yx-flowable-design/      # Process modeler service (Flowable 6.8 Modeler, 9204)
├── yx-form-engine/          # Form engine: form definitions & data storage (9205)
├── yx-document/             # Online documents: OnlyOffice integration (9206)
├── yx-im/                   # Instant messaging: WebSocket sessions & messages (9207)
├── yx-cloud-ui/             # Frontend (Vue 3 + Vite)
├── config/                  # Nacos config templates + nginx configs
├── sql/                     # Database scripts
├── docs/                    # Deployment docs, screenshots
├── tools/                   # Python code-gen & doc tools
└── pom.xml                  # Parent POM
```

## Prerequisites

| Dependency | Version |
| --- | --- |
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| MySQL | 8.0+ |
| Redis | 6.0+ |
| Nacos | 2.x |
| MinIO | Optional (file storage) |
| OnlyOffice Document Server | Optional (online docs) |

## Quick Start

### 1. Clone

```bash
git clone https://gitee.com/yx-project/yx-cloud.git
cd yx-cloud
```

### 2. Initialize Database

Run scripts in `sql/` as needed:

| Script | Purpose |
| --- | --- |
| `nacos.sql` | Nacos config database |
| `yx-cloud.sql` | Main DB (users, roles, dicts, logs, etc.) |
| `qrtz.sql` | Quartz scheduler tables |
| `yx-flowable.sql` | Flowable workflow DB + business extensions |
| `yx_form.sql` | Form engine DB |
| `yx_document.sql` | Online documents DB |
| `yx_im.sql` / `yx_im_moment.sql` | Instant messaging DB |
| `multi-tenant.sql` | Multi-tenant tables & columns |
| `yx-seata.sql` | Seata transaction tables (reserved, not yet enabled) |

### 3. Import Nacos Configs

Start Nacos, then import `config/*-dev.yml` files into the config center. Update MySQL, Redis, and MinIO connection details for your environment.

### 4. Start Backend

Start core services first, then business services:

```bash
mvn clean install -DskipTests

mvn -pl yx-gateway spring-boot:run
mvn -pl yx-auth spring-boot:run
mvn -pl yx-system spring-boot:run
mvn -pl yx-flowable-design spring-boot:run
mvn -pl yx-flowable-engine spring-boot:run
mvn -pl yx-form-engine spring-boot:run
mvn -pl yx-document spring-boot:run
mvn -pl yx-im spring-boot:run
```

### 5. Start Frontend

```bash
cd yx-cloud-ui
npm install
npm run dev
```

### 6. Access & Test Account

Live demo:

| Entry | URL | Credentials |
| --- | --- | --- |
| Demo Site | https://www.sxwzyx.com | `admin` / `123456` |
| OnlyOffice (same-origin reverse proxy) | https://www.sxwzyx.com (`/web-apps/`, `/coauthoring/` proxied to internal 8000) | same |

> Demo environment data is reset periodically. Do not upload sensitive files. Multi-tenant domain resolution matches `sys_tenant.domain` against the Host header.

Local development:

| Entry | URL | Credentials |
| --- | --- | --- |
| Frontend (dev) | http://localhost:3000 | `admin` / `123456` |
| Gateway | http://localhost:8080 | — |
| API Docs (gateway) | http://localhost:8080/doc.html | — |
| Nacos Console | http://localhost:8848/nacos | `nacos` / `nacos` |
| Spring Boot Admin | http://localhost:9201 | No auth (dev only) |
| MinIO Console | See `config/*-dev.yml` `minio.url` | `minio.accessKey` / `minio.secretKey` |

Service ports: Gateway 8080, Auth 9200, System 9201, Flowable Engine 9203, Flowable Design 9204, Form Engine 9205, Document 9206, IM 9207.

> Dev environment notes:
> - vite proxy `changeOrigin` must be `false` — otherwise the Host header is rewritten and tenant domain resolution fails.
> - Online docs require a separate OnlyOffice Document Server deployment with `VITE_ONLYOFFICE_URL` configured. Other features work without it.

For production deployment (Docker / Nginx / OnlyOffice), see [docs/部署文档.md](docs/部署文档.md).

## Inter-Service Contract

The gateway injects identity headers into downstream requests. Services read directly from headers — no cross-process ThreadLocal:

| Meaning | Header |
| --- | --- |
| User ID | `user_id` |
| Username | `username` |
| User Key | `user_key` |
| Dept ID | `dept_id` |
| Dept Name | `dept_name` |
| Tenant ID | `X-Tenant-Id` |
| Authorization | `Authorization` |
| Request Source | `from-source` (value `inner` for internal) |

Any service making Feign calls must implement a `FeignHeaderInterceptor` to forward these headers, otherwise downstream services lose identity context.

## Code Generation

- Online: System Tools → Code Generation, import table schema to generate frontend + backend CRUD
- Python CLI: `python tools/gen/gen.py` (config: `tools/gen/example.yml`)

## Roadmap

The following capabilities have completed requirement & design documents (see `.kiro/specs/`) but are not yet implemented:

| Item | Description |
| --- | --- |
| Batch Approval | Batch approve/reject similar tasks |
| Print & Export | Approval form print templates, PDF export, flow diagram image export |
| Version Management | Multi-version process definitions, version comparison & rollback |
| Process Reports | Process efficiency, node duration, approver workload analytics |
| External Form Integration | Integrate external business pages into workflow |
| Org-Picker Component | Department tree + user/role/post unified picker for node config & forms |
| Mobile Adaptation | H5 approval, messaging, to-do |
| Big Data Modeling Platform | Data source management, Kafka ingestion, Flink governance, Spark modeling, data asset catalog |
| IM Phase 2 | Document sharing messages, system notifications in chat, AI agent access, customer service |
| Distributed Transactions | Seata schema reserved (`sql/yx-seata.sql`), not yet wired into services |

Node assignee currently supports fixed assignee / candidate users / candidate groups. Dynamic strategies (role-based, department-based, initiator-selected) are also planned.

## Contributing

Issues and Pull Requests are welcome. Before submitting, please ensure:

1. New microservices do not import `yx-common` — each service carries its own independent common package
2. Identity information is read from request headers, not from new ThreadLocal contexts
3. Header name constants are defined in each service's own constants class — no hardcoded strings

## Support

If this project helps you, consider buying me a coffee or joining the WeChat group for discussion:

| WeChat Donation | WeChat Group |
| :---: | :---: |
| ![WeChat Donation](docs/images/wechat-donate.png) | ![WeChat Group](docs/images/wechat-group.png) |

## License

Licensed under the [MIT License](LICENSE). Free for commercial use — please retain the copyright notice.
