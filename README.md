# 🛒 E-Commerce Fullstack Application (Final Project)

Полноценный Fullstack-проект интернет-магазина, разработанный в рамках финального задания по курсу Java & Spring Boot. 
Проект разделен на два репозитория: **Backend** (REST API) и **Frontend** (Клиентская часть).

## 📌 Основная информация
- **Backend Стек:** Java 21, Spring Boot 4.0.5, Spring Security, JWT, Spring Data JPA, Hibernate, MySQL 8, Swagger/OpenAPI, Lombok, Maven.
- **Frontend Стек:** HTML5, CSS3, Vanilla JavaScript (Fetch API), Bootstrap 5.
- **Архитектура:** REST API, разделение на слои (Controller, Service, Repository, DTO), JWT-аутентификация.
- **Порт приложения:** `1515`
- **База данных:** `ecommerce_db`

## 🔗 Ссылки на репозитории
- **Backend API:** [Ссылка на этот репозиторий]
- **Frontend:** [Ссылка на репозиторий ecommerce-frontend]

---

## 🚀 Как запустить локально

### 1. Запуск Backend
1. Создайте базу данных в MySQL:
   `CREATE SCHEMA ecommerce_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;`
2. Настройте доступ к БД в `src/main/resources/application.properties` (url, username, password).
3. Запустите `EcommerceApplication.java`.
4. **Swagger UI** доступен по адресу: `http://localhost:1515/swagger-ui/index.html`

### 2. Запуск Frontend
1. Откройте папку с фронтендом в VS Code.
2. Запустите любой Live Server (например, расширение Live Server для VS Code) или откройте `login.html` в браузере.
3. Фронтенд автоматически взаимодействует с бэкендом по адресу `http://localhost:1515`.

---

## ✅ Реализованный функционал (Чек-лист ТЗ)

### 🏗️ Этап 1: База данных и Entity
- [x] Создание Spring Boot проекта, подключение MySQL, настройка Hibernate.
- [x] Создание структуры пакетов (`entity`, `repository`, `service`, `controller`, `dto`, `config`, `security`, `exception`, `filter`).
- [x] **Entity User:** `id`, `username`, `name`, `surname`, `email`, `password`, `role` (USER, SELLER, ADMIN), `enabled`.
- [x] **Entity Category, Product, Cart, CartItem, Order, OrderItem** со всеми связями (OneToOne, ManyToOne).

### 🔐 Этап 2: Безопасность и Auth API
- [x] **Spring Security & JWT:** `SecurityConfig`, `JwtAuthFilter`, `JwtService`. Защита эндпоинтов, выдача токенов.
- [x] **Валидация:** `@Valid` аннотации (email, размер пароля, цена > 0, количество > 0).
- [x] **Регистрация:** `POST /api/auth/register` (проверка уникальности, шифрование BCrypt, создание корзины).
- [x] **Логин:** `POST /api/auth/login` (выдача JWT, обработка неверных данных — 401 Unauthorized).
- [x] **Текущий юзер:** `GET /api/users/me`.

### 📦 Этап 3: Product & Category API
- [x] **Category API:** Полный CRUD. Доступ на изменение только ADMIN. Запрет удаления категории, если есть товары (409 Conflict).
- [x] **Product CRUD:** `GET`, `POST`, `PUT`, `DELETE`. Разграничение прав: SELLER может менять только свои товары, ADMIN — любые.

### 🔍 Этап 4: Поиск, Фильтрация, Сортировка, Пагинация
- [x] **Фильтрация:** `GET /api/products/filter` (поиск по `brand`/`model`, фильтр по `categoryId`, `minPrice`, `maxPrice`) с использованием JPA Specifications.
- [x] **Сортировка:** 4 эндпоинта (`sort-by-low-to-high` и т.д.) с использованием `Pageable` и `Sort`.
- [x] **Pagination:** Поддержка параметров `page` и `size`.

### 🖼️ Этап 5: File Upload API
- [x] Создан `ProductFileService`.
- [x] `POST /api/products/{id}/image` (MultipartFile, проверка JPG/PNG, лимит 5MB, сохранение в `uploads/images`).
- [x] `GET /api/products/{id}/image` (публичный доступ к файлу).
- [x] `DELETE /api/products/{id}/image`.

### 🛒 Этап 6: Cart API
- [x] `GET /api/cart`, `POST /api/cart/items`, `PUT /api/cart/items/{id}`, `DELETE /api/cart/items/{id}`, `DELETE /api/cart`.
- [x] Проверка остатков на складе (`amount`). Автоматический расчет `totalPrice`.

### 📦 Этап 7: Order API
- [x] `POST /api/orders` (оформление заказа строго внутри `@Transactional`: проверка склада, списание `amount`, создание `Order` и `OrderItem`, очистка корзины).
- [x] `GET /api/orders/my` (история заказов).
- [x] `PUT /api/orders/{id}/status` (смена статуса ADMIN-ом, при CANCELLED товары возвращаются на склад).

### 🛡️ Этап 8: Exception Handling & Swagger
- [x] **GlobalExceptionHandler:** Обработка 400, 401, 403, 404, 409. Кастомные исключения (`NotFoundException`, `ConflictException`, `ForbiddenException` и др.). Возврат ошибок в едином JSON-формате.
- [x] **Swagger:** Подключен, настроена кнопка Authorize для JWT.

### 🌐 Этап 9: Frontend Интеграция
- [x] **Подключение:** Все страницы (Auth, Shop, Product, Cart, Checkout, Orders) связаны с REST API.
- [x] **Запрет localStorage:** Данные корзины и товаров тянутся только из БД. В `localStorage` хранится исключительно JWT-токен.
- [x] **UX/UI:** Кастомные всплывающие уведомления об ошибках (Toast) в стиле сайта вместо стандартных `alert()`. Роль-ориентированный интерфейс (кнопка "Create Product" видна только SELLER/ADMIN).
- [x] **Картинки:** Настроена корректная отрисовка загруженных изображений через API.
