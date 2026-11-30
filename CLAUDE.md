# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

ContiNew Admin is a Spring Boot 3 + Vue 3 backend management framework. This is the **backend repository** using Java 17, Spring Boot 3.3.11, MyBatis Plus, Sa-Token, and ContiNew Starter 2.12.0.

**Key Characteristics:**
- Multi-module Maven project with modular architecture
- RBAC-based permission system with data permissions
- Code generation capabilities for rapid CRUD development
- Custom education business module (`continew-module-education`) alongside system module
- Integration with third-party services (Feishu, WeChat, ClassIn)

## Development Commands

### Build and Run

```bash
# Clean and compile (formats code automatically via Spotless plugin)
mvn clean compile

# Package without tests
mvn clean package -DskipTests

# Run the application
cd continew-webapi
mvn spring-boot:run

# Or run the JAR after packaging
java -jar continew-webapi/target/app/bin/continew-admin.jar
```

**Important:** The Spotless plugin runs during `compile` phase and auto-formats all code. Close all code editor windows before running `mvn compile` to avoid IDE auto-format conflicts.

### Testing

```bash
# Run tests (currently skipped by default in pom.xml)
mvn test

# Run specific test
mvn test -Dtest=YourTestClass
```

### Code Quality

```bash
# Run Sonar analysis
mvn clean verify sonar:sonar -Psonar
```

### Deployment

```bash
# 1. Package the project
mvn clean package -DskipTests

# 2. Deploy using custom script (uploads to remote server)
./deploy.sh

# 3. Restart on server
ssh tx "cd /www/wwwroot/continew-admin && ./restart.sh"
```

**One-liner for full deployment:**
```bash
mvn clean package -DskipTests && ./deploy.sh && ssh tx "cd /www/wwwroot/continew-admin && kill -9 $(lsof -ti:8080) 2>/dev/null; nohup java -jar bin/continew-admin.jar > app.log 2>&1 &"
```

## Architecture

### Module Structure

```
continew-admin (root)
├── continew-webapi          # API layer + packaging module (entry point)
├── continew-module-system   # System management (users, roles, depts, etc.)
├── continew-module-education # Custom education business module
├── continew-common          # Shared utilities, base classes, constants
├── continew-plugin          # Plugins (generator, schedule, open API)
└── continew-extension       # Extensions (schedule server, etc.)
```

**Dependency Flow:** `continew-webapi` → `continew-module-*` → `continew-common`

All business modules depend on `continew-common`, which must be deployed first.

### Layer Architecture

Each business module follows a standard layered structure:

```
model/
  ├── entity/      # Database entities (MyBatis Plus)
  ├── req/         # Request DTOs (from client)
  ├── resp/        # Response DTOs (to client)
  └── query/       # Query condition objects
mapper/            # MyBatis Plus mappers
service/           # Business logic (interface + impl)
  └── impl/
controller/        # REST API endpoints (in continew-webapi)
```

### CRUD Framework Pattern

Controllers extend `BaseController` for automatic CRUD operations:

```java
@Tag(name = "部门管理 API")
@RestController
@CrudRequestMapping(value = "/system/dept", api = {Api.TREE, Api.GET, Api.CREATE, Api.UPDATE, Api.DELETE, Api.EXPORT})
public class DeptController extends BaseController<DeptService, DeptResp, DeptResp, DeptQuery, DeptReq> {
    // Automatic CRUD APIs generated with permission checks
}
```

**Available APIs:** `LIST`, `PAGE`, `TREE`, `GET`, `CREATE`, `UPDATE`, `DELETE`, `EXPORT`

The `BaseController` automatically handles:
- Permission checks (via Sa-Token, format: `module:resource:action`)
- CRUD operations delegation to service layer
- Response wrapping (via `continew-starter-web`)

### Authentication & Authorization

- **Framework:** Sa-Token with JWT
- **Login Types:** Account, Email, Phone, Social (via JustAuth)
- **Permission Model:** RBAC with data permissions
- **Token Storage:** Redis (configurable via `sa-token.extension.dao.type`)
- **Multi-Client Support:** Different token lifetimes for PC, Mini Program, etc.

Token configuration is dynamically maintained via "System Management > System Config > Client Config".

### Configuration Management

**Environment Profiles:**
- `application.yml` - Common configuration
- `application-dev.yml` - Development environment
- `application-prod.yml` - Production environment
- `application-feishu.yml` - Feishu integration
- `application-classin.yml` - ClassIn integration

**Environment Variables (for sensitive data):**
- `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PWD`, `DB_NAME`
- `REDIS_HOST`, `REDIS_PORT`, `REDIS_PWD`, `REDIS_DB`

### Database Management

- **ORM:** MyBatis Plus with automatic CRUD
- **Migration:** Liquibase (disabled by default in dev, use `spring.liquibase.enabled=true`)
- **Connection Pool:** Hikari
- **SQL Monitoring:** P6Spy (dev only, for SQL performance analysis)

**Supported Databases:** MySQL 8.0.33+ (primary), PostgreSQL (alternative)

**Database Initialization:**

There are **TWO separate** `main_table.sql` files serving different purposes:

1. **System Tables** (Liquibase-managed):
   - Location: `continew-webapi/src/main/resources/db/changelog/mysql/main_table.sql`
   - Tables: `sys_*` prefix (sys_user, sys_role, sys_dept, sys_menu, etc.)
   - Managed by Liquibase via `db.changelog-master.yaml`
   - Auto-executed when `spring.liquibase.enabled: true`

2. **Education Business Tables** (Manual SQL):
   - Location: `continew-module-education/src/main/resources/sql/main_table.sql`
   - Tables: `edu_*` prefix (edu_student, edu_teacher, edu_booking, edu_card, etc.)
   - **NOT managed by Liquibase** - must be executed manually
   - Contains ~20 education-specific tables

**Liquibase Structure** (`continew-webapi/src/main/resources/db/changelog/`):
```
db/changelog/
├── db.changelog-master.yaml    # Main changelog file
├── mysql/
│   ├── main_table.sql          # System tables (sys_*)
│   ├── main_column.sql         # Column additions/modifications
│   ├── main_data.sql           # Initial seed data
│   └── plugin/                 # Plugin tables (generator, schedule, open API)
└── postgresql/                 # PostgreSQL equivalents
```

**To initialize database:**
1. Create database: `CREATE DATABASE continew_admin DEFAULT CHARACTER SET utf8mb4;`
2. Set `spring.liquibase.enabled: true` in `application-dev.yml`
3. Start application - Liquibase auto-creates system tables and inserts seed data
4. **Manually execute** `continew-module-education/src/main/resources/sql/main_table.sql` for education tables

**System Tables (sys_*):**
- `sys_user` - User accounts
- `sys_role` - Roles with data permissions
- `sys_dept` - Department tree structure
- `sys_menu` - Menu/permission tree
- `sys_role_menu` / `sys_role_dept` / `sys_user_role` - Association tables

**Education Tables (edu_*):**
- `edu_student` - Students with WeChat integration
- `edu_teacher` - Teachers with payment info
- `edu_booking` - Course bookings
- `edu_card` - Student membership cards
- `edu_course` / `edu_lesson` - Courses and lessons
- `edu_transaction` / `edu_order` - Financial records
- `edu_salary` - Teacher salary calculations
- `classin_user` - ClassIn platform integration

### Key Dependencies (ContiNew Starter)

This project heavily relies on **ContiNew Starter** modules for enhanced Spring Boot capabilities:

- `continew-starter-web` - Global response wrapper, exception handling
- `continew-starter-extension-crud` - CRUD framework with BaseController
- `continew-starter-security-crypto` - Password encoding, encryption
- `continew-starter-cache-redisson` - JetCache integration
- `continew-starter-log-interceptor` - API request/response logging
- `continew-starter-trace` - TLog distributed tracing

Refer to [ContiNew Starter docs](https://github.com/continew-org/continew-starter) for configuration details.

## Important Patterns

### Adding a New CRUD Module

1. **Create entity** in `model/entity/` with MyBatis Plus annotations
2. **Create DTOs** (Req, Resp, Query) in `model/`
3. **Create Mapper** interface extending `BaseMapper<Entity>`
4. **Create Service** extending `BaseService<L, D, Q, C>`
5. **Create Controller** in `continew-webapi/controller/` extending `BaseController`
6. **Add to API docs group** in `application.yml` under `springdoc.group-configs`

### Code Generation

Use the built-in code generator:
1. Design database table
2. Access `/system/code/generator` API
3. Configure generation options (table name, module, package)
4. Preview and download generated code
5. Integrate into project

### Custom Business Logic

For operations beyond standard CRUD:
1. Add custom methods to Service interface/impl
2. Create controller methods NOT using `@CrudRequestMapping`
3. Add explicit permission checks with `@SaCheckPermission` or `StpUtil.checkPermission()`

### Multi-Tenancy & Data Permissions

Data permissions are configured per role via "Role Management > Data Permission". Implementation uses MyBatis Plus interceptors in the service layer.

## Project-Specific Notes

### Education Module

The `continew-module-education` is a custom business module containing:
- Student/Teacher management
- Course/Class management
- Integration with Feishu for attendance
- Integration with ClassIn for live classes
- WeChat Mini Program authentication

**Key integrations:** Feishu API, ClassIn API, WeChat Pay, WeChat Mini Program

### Deployment Module Dependency

When deploying, upload modules in this order (see `deploy.sh`):
1. **continew-common** (base classes, must be first)
2. continew-module-system
3. continew-module-education
4. continew-admin.jar (main application)

This order ensures class loading dependencies are satisfied.

### Password Security

Passwords use BCrypt encoding. If modifying password encoding:
- Update `continew-starter.security.password.encoding-id` in `application.yml`
- Update `BCryptEncryptor` in `continew-common` config package

### API Documentation

- **Dev Access:** http://localhost:8000/doc.html (Knife4j UI)
- **OpenAPI JSON:** http://localhost:8000/v3/api-docs
- **Groups:** All, Auth, Common, System, Monitor, Schedule, Open, Code

### File Storage

Configured via "System Management > System Config > Storage Config". Supports:
- Local storage
- S3-compatible object storage (Aliyun OSS, Huawei OBS, MinIO, etc.)

Uses X File Storage library for unified API across storage providers.

## Common Issues

### NoSuchMethodError after deployment

**Cause:** `continew-common` JAR not updated on server.

**Solution:** Ensure `continew-common-3.7.0-SNAPSHOT.jar` is uploaded before restarting. The `deploy.sh` script handles this correctly.

### StpLogic instance mismatch

**Issue:** Multiple Sa-Token login types cause context conflicts.

**Solution:** Use explicit StpLogic instances (see `修复说明-StpLogic拦截器.md`):
```java
@Resource
private StpLogic stpLogicForAdmin;  // For admin users
@Resource  
private StpLogic stpLogicForStudent; // For students
```

### Database migration not running

Liquibase is disabled by default in development. Enable with:
```yaml
spring.liquibase.enabled: true
```

### Redis connection issues

Check environment variables or directly configure in `application-dev.yml`:
```yaml
spring.data.redis:
  host: ${REDIS_HOST:127.0.0.1}
  port: ${REDIS_PORT:6379}
  password: ${REDIS_PWD:}
```

## Code Standards

- **Style Guide:** Alibaba Java Coding Guidelines (Huangshan Edition)
- **Auto-formatting:** Spotless plugin (runs on `mvn compile`)
- **License Header:** Applied automatically to all Java files
- **Commit Convention:** Angular commit message format (use Git Commit Template plugin)
- **Comment Coverage:** Target >45%
- **API Docs:** All request parameters must have `@Schema` examples

**Before committing:**
1. Close all editor windows
2. Run `mvn compile` to format code
3. Commit without opening files again (avoid IDE reformatting)

## References

- [Online Documentation](https://continew.top)
- [Frontend Repository](https://github.com/continew-org/continew-admin-ui)
- [ContiNew Starter](https://github.com/continew-org/continew-starter)
- [Demo Environment](https://continew.top/admin/guide/demo.html)
