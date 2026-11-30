# VOID CLIENT (Fabric 1.21.11, Java 21)

## Build
- GitHub: push โปรเจกต์ → แท็บ Actions → `build` → ดาวน์โหลด artifact `void-client-jar` (ไฟล์ใน `build/libs/void-client-1.0.0.jar` ใช้อัปโหลด Modrinth)
- เครื่องตัวเอง: `gradle build` (Gradle 8.14+, JDK 21)
- ถ้าโปรเจกต์เดิมของคุณ build ผ่านอยู่แล้ว ให้คงค่า `gradle.properties` เดิมไว้ แล้ววางเฉพาะ `src/` ทับ

## Controls
- Right Shift = เปิด/ปิด GUI (เปลี่ยนได้ที่ CLIENT > Krypton > GUI Key)
- คลิกจุดซ้ายของ Module = เปิด/ปิด | คลิกชื่อ = เปิด Settings | คลิกขวา = เปิด/ปิด
- ลากหัวคอลัมน์ = ย้ายหน้าต่าง | ลาก HUD panel (กรอบม่วง) = ย้าย HUD | ล้อเมาส์ = เลื่อนรายการ
- Config: `.minecraft/config/voidclient.json`

## Font
`assets/voidclient/font/ui.json` ใช้ Liberation Sans (OFL) — เปลี่ยนฟอนต์ได้โดยวางไฟล์ .ttf ใหม่ในโฟลเดอร์เดียวกันแล้วแก้ชื่อใน ui.json
ปิดฟอนต์ได้ที่ Krypton > Custom Font

## Structure
core/ (Category, CategoryManager) · setting/ · module/ (Module, ModuleManager, โมดูลที่เขียนจริง) · config/ConfigManager · input/KeybindManager · hud/HudManager · gui/ (VoidScreen, Render)
