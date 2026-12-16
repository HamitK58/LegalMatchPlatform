# ⚖️ LegalMatch Platform

**Yapay Zeka Destekli Hukuki Eşleştirme, Talep Analizi ve Dosya Yönetim Platformu**

![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen?style=flat-square&logo=springboot)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Docker-blue?style=flat-square&logo=postgresql)
![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT%20%2B%20RBAC-red?style=flat-square&logo=springsecurity)
![Gemini AI](https://img.shields.io/badge/Google%20Gemini-AI%20Triage-8E75B2?style=flat-square&logo=googlegemini)
![Tests](https://img.shields.io/badge/Tests-28%2F28%20Passing-success?style=flat-square)

**LegalMatch**, vatandaşların (müvekkillerin) hukuki sorunlarını doğal dilde aktardığı, **Google Gemini AI** tarafından otomatik olarak analiz edilip ilgili hukuk dalına (*İş Hukuku, Ceza Hukuku, Aile Hukuku, Tüketici Hukuku, Bilişim Hukuku vb.*) sınıflandırıldığı ve yalnızca o alanda uzman, baro onaylı avukatların havuzuna düşerek eşleştirildiği güvenli bir **Spring Boot** web uygulamasıdır.

---

## 📸 Ekran Görüntüleri

| Giriş Ekranı (`/login`) | Vatandaş Paneli (`Dosyalarım`) |
| :---: | :---: |
| ![Giriş Ekranı](docs/screenshots/login.png) | ![Vatandaş Paneli](docs/screenshots/dashboard-client.png) |

| Avukat Paneli (`Gelen Kutusu & Havuz`) | AI Analiz & Dosya Detay Çekmecesi |
| :---: | :---: |
| ![Avukat Paneli](docs/screenshots/dashboard-lawyer.png) | ![Dosya Detayı](docs/screenshots/ticket-detail.png) |

---

## ✨ Temel Özellikler

* **🤖 Gemini AI ile Otomatik Hukuki Triyaj & Özetleme:** Vatandaşın girdiği olay örgüsünü analiz ederek yapılandırılmış JSON şeması (`responseSchema`) ile 7 sabit hukuk dalından birine atar ve avukatlar için kısa bir hukuki özet üretir.
* **🔐 Rol Bazlı Erişim Kontrolü (RBAC) & Baro Doğrulaması:** Vatandaş (`ROLE_CLIENT`) ve Avukat (`ROLE_LAWYER`) rolleri kesin sınırlarla ayrılmıştır. Avukat kayıtlarında baro sicil numarası zorunludur ve `verified=true` onayı olmayan avukatlar dava havuzuna erişemez.
* **⚡ Eşzamanlılık Koruması (Optimistic Locking):** Birden fazla avukatın aynı davayı aynı milisaniyede üstlenmeye çalışması (Race Condition) durumunda `@Version` iyimser kilitleme mekanizması devreye girer; yalnızca 1 avukat `200 OK`, diğerleri `409 Conflict` yanıtı alır.
* **📋 Kanban & Liste Görünümü:** Talepler `Açık`, `İşlemde` ve `Kapandı` durumlarına göre takip edilir; avukatlar kendi uzmanlık alanlarına göre filtrelenmiş havuzdan dava üstlenip süreci tamamlayabilir.

---

## 🛡️ Güvenlik ve Mimari Kazanımlar

Bu proje, kapsamlı bir **6 aşamalı güvenlik ve mimari denetimden** geçirilerek üretim (production) standartlarına yaklaştırılmıştır:

* **XSS & Oturum Güvenliği:** Tüm arayüz çıktılarında `escapeHtml()` uygulanır; JWT token'ları `HttpOnly; SameSite=Strict` çerezlerde saklanır ve `Content-Security-Policy (CSP)`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` başlıkları aktiftir.
* **AI Güvenlik Sınırları (Guardrails) & Dayanıklılık:** Prompt enjeksiyonuna karşı `<USER_ISSUE>` sınırları kullanılır. Yapay zekanın tanımlı olmayan bir kategori üretmesi durumunda sistem otomatik olarak `Genel Hukuk` kategorisine düşer (fallback). API anahtarı URL yerine `x-goog-api-key` başlığıyla gönderilir; harici çağrı `@Transactional` dışındadır ve timeout + retry politikasına sahiptir.
* **Temiz Hata Yönetimi (Zero Leakage):** Global exception handler ile iç SQL, Hibernate veya sınıf adları kesinlikle dışarı sızdırılmaz; standart HTTP durum kodları (`400`, `401`, `403`, `404`, `409`, `502`) döndürülür.
* **Dışsallaştırılmış Gizli Bilgiler:** Veritabanı şifreleri, `JWT_SECRET` ve `GEMINI_API_KEY` tamamen ortam değişkenlerine taşınmıştır; demo giriş butonları ve örnek veriler yalnızca `dev` profilinde aktiftir.

---

## 🛠️ Teknoloji Yığını

* **Backend:** Java 21, Spring Boot 4.1.1, Spring Security 7, Spring Data JPA, Jakarta Validation
* **Veritabanı:** PostgreSQL (Docker), H2 In-Memory (İzole Test Ortamı)
* **Yapay Zeka:** Google Gemini API (`RestClient` + Structured Output)
* **Frontend:** Thymeleaf, Vanilla JavaScript, Modern CSS (Kanban & Slide-over Drawer)
* **Test:** JUnit 5, Spring Boot Test, MockMvc

---

## 🔌 Temel API Uç Noktaları

| Metod | Uç Nokta | Yetki | Açıklama |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Herkese Açık | Vatandaş veya sicil numaralı avukat kaydı |
| `POST` | `/api/v1/auth/authenticate` | Herkese Açık | Giriş yapar ve `HttpOnly` JWT çerezi oluşturur |
| `POST` | `/api/v1/auth/logout` | Oturumlu | Oturum çerezini güvenli şekilde sıfırlar |
| `GET` | `/api/v1/users/me` | Oturumlu | Aktif kullanıcının rol ve doğrulama bilgisini döner |
| `POST` | `/api/v1/tickets` | `ROLE_CLIENT` | AI analiziyle yeni hukuki talep oluşturur |
| `GET` | `/api/v1/tickets/my-tickets` | `ROLE_CLIENT` | Vatandaşın kendi oluşturduğu talepleri listeler |
| `GET` | `/api/v1/tickets/pool` | `ROLE_LAWYER` (Onaylı) | Uzmanlık alanına uyan açık dava havuzunu getirir |
| `POST` | `/api/v1/tickets/{id}/claim` | `ROLE_LAWYER` (Onaylı) | Talebi optimistic lock ile üstlenir (`200` / `409`) |
| `POST` | `/api/v1/tickets/{id}/close` | `ROLE_LAWYER` (Atanan) | Üstlenilen davayı tamamlayıp kapatır |
| `GET` / `PUT` | `/api/v1/lawyers/expertises` | `ROLE_LAWYER` | Avukatın uzmanlık alanlarını görüntüler/günceller |

---

## 🚀 Kurulum ve Çalıştırma

### 1. Gereksinimler
* Java 21+
* Docker & Docker Compose
* Google AI Studio'dan alınmış ücretsiz bir `GEMINI_API_KEY`

### 2. Ortam Değişkenlerini Hazırlayın
Proje kökündeki `.env.example` dosyasını kopyalayarak kendi `.env` dosyanızı oluşturun (`.env` dosyası `.gitignore` içindedir):

```bash
cp .env.example .env
```

Aşağıdaki ortam değişkenlerini tanımlayın:
```env
DB_USERNAME=postgres
DB_PASSWORD=guclu_bir_sifre
JWT_SECRET=en_az_256_bit_base64_gizli_anahtar
GEMINI_API_KEY=senin_gemini_api_anahtarin
SPRING_PROFILES_ACTIVE=dev
```

### 3. Veritabanını Başlatın ve Uygulamayı Çalıştırın
```bash
# PostgreSQL konteynerini ayağa kaldırın
docker-compose up -d

# Uygulamayı dev profiliyle başlatın (Windows)
.\mvnw.cmd spring-boot:run
```
Uygulama **`http://localhost:8081`** adresinde çalışacaktır. `dev` profili aktifken `/login` ekranında tek tıkla test edebileceğiniz **Demo Vatandaş** ve **Demo Avukat** butonları otomatik olarak görünür.

---

## 🧪 Testler ve Doğrulama

Test paketi tamamen izole **H2 in-memory** veritabanı üzerinde çalışır; herhangi bir dış ortam değişkeni veya Docker konteyneri gerektirmeden tek komutla çalıştırılabilir:

```bash
.\mvnw.cmd test
```

* **Birim & Entegrasyon Testleri:** `28 / 28` geçti (`JwtServiceTest`, `AuthenticationServiceTest`, `TicketServiceTest`, `SecurityAndValidationTest`, `LegalMatchPlatformApplicationTests`)
* **Kara Kutu API & Güvenlik Doğrulaması:** XSS, sahte JWT, onaysız avukat erişimi, eşzamanlı 15×4 talep üstlenme yarış testi ve AI fallback senaryoları dahil `49 / 49` senaryo başarıyla doğrulandı.

---

## 🗺️ Gelecek Yol Haritası (Production İyileştirmeleri)
* Kısa ömürlü Access Token + Refresh Token rotasyonu (veya Redis tabanlı token kara listesi)
* Kimlik doğrulama uç noktalarında IP bazlı Rate-Limiting (Bucket4j / Reverse Proxy)
* Veritabanı şema sürümleme için Flyway / Liquibase migration entegrasyonu