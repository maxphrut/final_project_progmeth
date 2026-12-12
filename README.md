# Pokémon Tower Defense

Final Project, 2110215 Programming Methodology (ภาคการศึกษาที่ 1 ปีการศึกษา 2568)

ผู้จัดทำ

- ปัณณทัต มาสันติสุข รหัสนิสิต 6831345621
- ภฤศ นำศิริกุล รหัสนิสิต 6831357121

เกมป้องกันฐานด้วยโปเกม่อน เขียนด้วย Java 21 และ JavaFX 21 เลือกทีม 3 สายจาก 5 สาย (Attack: Charizard, Garchomp, Greninja / Defense: Snorlax, Steelix) วางสาย Attack ข้างถนนเพื่อตีลูกโปเกบอล และวางสาย Defense บนถนนเพื่อขวาง รอดให้ครบ 20 wave เพื่อชนะ ทุก wave มีบอสเป็นโปเกม่อนในตำนาน และทุก 10 wave เป็นไททัน

## ในนี้มีอะไรบ้าง

| ไฟล์ / โฟลเดอร์ | คืออะไร |
| --- | --- |
| `PokemonTowerDefense-1.0.jar` | ไฟล์เกมที่รันได้ทันที (รวม JavaFX, รูป และเสียงไว้ข้างในแล้ว) |
| `Report.pdf` | รายงาน: คู่มือการเล่น, UML, หลัก OOP ที่ใช้, JUnit |
| `UML/` | UML Class Diagram แยกตามแพ็กเกจ และแบบเต็ม (PNG และ SVG) |
| `JavaDoc/` | JavaDoc ของทุกคลาส เปิด `JavaDoc/index.html` |
| `2110215_2025_FinalProject/` | ซอร์สโค้ด (Gradle project) |

## วิธีเล่น

ต้องมี Java 21 ขึ้นไป

```
java -jar PokemonTowerDefense-1.0.jar
```

## วิธีรันจากซอร์สโค้ด

เปิดโฟลเดอร์ `2110215_2025_FinalProject` ใน IntelliJ IDEA (เป็น Gradle project) หรือใช้คำสั่ง

```
cd 2110215_2025_FinalProject
gradlew run        # เล่นเกม
gradlew test       # JUnit 5: 85 เทสต์
gradlew javadoc    # สร้าง JavaDoc ที่ build/docs/javadoc
gradlew jar        # สร้าง build/libs/PokemonTowerDefense-1.0.jar
```

## ปุ่ม

| ปุ่ม | ทำอะไร |
| --- | --- |
| SPACE | เริ่มเกม (wave ต่อไปมาเอง) / หยุด / เล่นต่อ |
| 1–3 | เลือกโปเกม่อนในร้าน แล้วคลิกบนแมพเพื่อวาง |
| E / S | Evolve / ขายตัวที่เลือก |
| Q / W / H | ซื้อ X Attack / X Speed / X HP |
| F | ความเร็ว x1 / x2 / x3 |
| M | ปิด/เปิดเสียง |
