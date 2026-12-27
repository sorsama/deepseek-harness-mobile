<p align="center">
  <img src="docs/images/banner.jpg" alt="DSH Mobile นำ DeepSeek Harness มาไว้บนมือถือของคุณ" width="100%">
</p>

<h1 align="center">DSH Mobile</h1>

<p align="center">
  แอป Android (พร้อมรุ่นเบต้าสำหรับ iPhone และ iPad) สำหรับสั่งงาน <a href="https://github.com/deepseek-ai/deepseek-harness">DeepSeek Harness</a> จากมือถือของคุณ
</p>

<p align="center">
  <a href="https://dshm.zyphite.com"><img alt="Website" src="https://img.shields.io/badge/website-dshm.zyphite.com-4176E6?style=flat-square"></a>
  <a href="https://dshm.zyphite.com/th/beta"><img alt="Google Play Closed Beta" src="https://img.shields.io/badge/Google%20Play-closed%20beta-01875F?style=flat-square&logo=googleplay&logoColor=white"></a>
  <a href="https://discord.gg/KNQSuDfhYv"><img alt="Discord" src="https://img.shields.io/badge/Discord-join%20the%20chat-5865F2?style=flat-square&logo=discord&logoColor=white"></a>
  <a href="https://github.com/sponsors/sorsama"><img alt="Sponsor" src="https://img.shields.io/badge/Sponsor-GitHub%20Sponsors-EA4AAA?style=flat-square&logo=githubsponsors&logoColor=white"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/sorsama/deepseek-harness-mobile?style=flat-square"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/actions/workflows/ci.yml"><img alt="CI" src="https://img.shields.io/github/actions/workflow/status/sorsama/deepseek-harness-mobile/ci.yml?branch=main&style=flat-square"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square">
  <img alt="iOS 15+ beta" src="https://img.shields.io/badge/iOS-15%2B%20beta-0A84FF?style=flat-square">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-blue?style=flat-square"></a>
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.zh-CN.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.fr.md">Français</a> ·
  <b>ไทย</b>
</p>

DeepSeek Harness คือเอเจนต์เขียนโค้ดด้วย AI ที่รันอยู่บนคอมพิวเตอร์ของคุณและมีหน้าเว็บไว้ใช้งาน
DSH Mobile เชื่อมต่อกับ harness ตัวนั้น แล้วให้คุณสั่งงานได้แบบเดียวกันผ่านแอป Android แบบเนทีฟ
คุณเริ่มงานไว้ที่โต๊ะทำงานได้ จากนั้นก็ตามดูงาน ตอบคำถาม และอนุมัติคำสั่งของมันจากมือถือ

ไม่ต้องมีคอมพิวเตอร์ก็ได้ บนมือถือ Android ส่วนใหญ่ แอปรัน harness เองได้ แค่แตะ **ตั้งค่า** ครั้งเดียว
มือถือก็มี harness ของตัวเอง ถ้าคุณรัน harness บนคอมพิวเตอร์อยู่แล้ว แอปก็เชื่อมต่อกับตัวนั้นได้ ผ่าน
Wi-Fi หรือจากที่ไหนก็ได้ผ่านรีเลย์

แอปนี้ไม่ใช่แอปทางการ แต่เป็นแอปที่ชุมชนสร้างขึ้น

[เว็บไซต์ของโปรเจกต์](https://dshm.zyphite.com) สรุปภาพรวมไว้ในหน้าเดียว ส่วน[สารบัญเอกสาร](docs/README.md)และ[คู่มือผู้ใช้](docs/USER-GUIDE.md) (ภาษาอังกฤษ) ครอบคลุมทุกหน้าจอ วิธีตั้งค่า และเอกสารนักพัฒนา (ดู [wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki) ด้วย)

มีคำถาม ติดปัญหา หรืออยากคุยเล่น มาที่ [Discord](https://discord.gg/KNQSuDfhYv) ได้เลย

## ภาพหน้าจอ

| เชื่อมต่อ | แชท | เส้นทาง | รายละเอียด |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/home.png" width="200" alt="หน้าจอเชื่อมต่อที่กรอกที่อยู่ของ harness ไว้ในช่องที่อยู่"> | <img src="docs/images/chat.png" width="200" alt="คำตอบกำลังสตรีมเข้ามา แถบด้านบนขึ้นว่า “กำลังทำงาน” และมีปุ่มหยุดแสดงอยู่"> | <img src="docs/images/trajectory.png" width="200" alt="แท็บเส้นทางที่แสดงการเรียกเครื่องมือทุกครั้งในเทิร์นแรก"> | <img src="docs/images/session-info.png" width="200" alt="แผงรายละเอียดที่แสดงเซสชัน โมเดล การใช้บริบท และกิจกรรม"> |
| วางลิงก์ที่ harness พิมพ์ออกมา ก็เชื่อมต่อและลงชื่อเข้าใช้เรียบร้อย | คำตอบทยอยสตรีมเข้ามา การเรียกเครื่องมือจะพับรวมเป็นแถวเดียวที่กดเปิดดูได้ | การเรียกเครื่องมือทุกครั้ง แยกตามเทิร์น | โมเดล บริบท เป้าหมาย โหมดวางแผน และงานเบื้องหลังของเซสชัน |

| ซับเอเจนต์ | เทอร์มินัล | เซสชัน | ดูตัวอย่าง |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/subagent.png" width="200" alt="บทสนทนาของซับเอเจนต์ พร้อมสิ่งที่มันค้นพบ และช่องสำหรับพิมพ์ข้อความถามต่อ"> | <img src="docs/images/terminal.png" width="200" alt="เทอร์มินัลบนคอมพิวเตอร์ที่รัน harness แสดงการรันเทสต์ที่ผ่าน"> | <img src="docs/images/sessions.png" width="200" alt="แผงเซสชันเรียงตามการอัปเดตล่าสุด มีการ์ดของเซสชันที่ต้องการให้คุณมาดู เซสชันที่กำลังทำงาน และหัวข้อวันที่"> | <img src="docs/images/preview.png" width="200" alt="README ในมุมมองเต็ม แสดงผลเหมือนบน GitHub มีป้ายกำกับ ตาราง และบล็อกโค้ด"> |
| อ่านว่าซับเอเจนต์ทำอะไรไปบ้าง แล้วส่งข้อความถามต่อให้มัน | shell จริงบนคอมพิวเตอร์ที่รัน harness | เห็นได้ในพริบตาว่าอะไรกำลังทำงานและอะไรรอคุณอยู่ เรียงตามการอัปเดตล่าสุด จัดกลุ่มตามโปรเจกต์ หรือจัดลำดับเองก็ได้ | README ที่แสดงผลเหมือนบน GitHub เต็มหน้าจอ |

| รูปลักษณ์ | ตัวเลือกสี | ธีมสว่าง | ธีมมืด |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/appearance.png" width="200" alt="การตั้งค่ารูปลักษณ์ที่มีสีเน้นแบบกำหนดเอง ขนาดตัวอักษร และตัวเลือกการตอบสนองแบบสัมผัส"> | <img src="docs/images/accent-picker.png" width="200" alt="ตัวเลือกสีแบบกำหนดเอง มีแถบสี พื้นที่ความสว่าง และช่องรหัส hex"> | <img src="docs/images/light.png" width="200" alt="หน้าแชทในธีมสว่าง"> | <img src="docs/images/dark.png" width="200" alt="หน้าแชทในธีมมืด"> |
| สีเน้น 7 สี หรือสีไหนก็ได้ที่ชอบ และการตอบสนองแบบสัมผัสที่ลองได้เลย | เลือกสีจากแถบและพื้นที่สี หรือพิมพ์รหัส hex | ธีมสว่างโทนกระดาษอบอุ่น | ธีมมืด หรือตามระบบ |

## ทำอะไรได้บ้าง

- แชทกับเอเจนต์ คำตอบสตรีมเข้ามาพร้อมการให้เหตุผล บล็อกโค้ด และการเรียกเครื่องมือ แนบรูปภาพและไฟล์ อ้างถึงไฟล์และเซสชันด้วย `@` เรียกคำสั่ง/สกิลด้วย `/` และแตะช่องพิมพ์ตอนยังไม่เปิดเซสชันเพื่อสร้างหรือเปิดเซสชันพร้อมโฟกัสคีย์บอร์ดได้ทันที
- พิมพ์ด้วยเสียงบน Android ผ่านระบบรู้จำเสียงของเครื่อง (เน้นโมเดลออฟไลน์ รองรับ 11 ภาษา กด `Ctrl+M` จากคีย์บอร์ด โดยเสียงไม่ถูกส่งไปที่ harness)
- ปรับระดับรายละเอียดได้: **Work steps** 4 ระดับ (**Compact**, **Standard**, **Detailed**, **Fully expanded**), ตัวดูผลลัพธ์เต็มหน้าจอแบบค้นหาได้, **Auto-translate thought process**, กด **Retry** หลังเทิร์นที่ล้มเหลว (`0.2.2-rc.2+`) และ **Rewind** (เมื่อมี `dsh-rewind-plugin`)
- กดค้างที่ข้อความ การเรียกเครื่องมือ หรือไฟล์ (คลิกขวาบนเดสก์ท็อป) เพื่อคัดลอก แก้แล้วส่งใหม่ อ้างถึงไฟล์ ดู JSON ดิบ หรือย้อนกลับ และแตะที่อื่นเพื่อล้างการเลือกข้อความ
- ตอบสิ่งที่เอเจนต์รอ: อนุมัติ/ปฏิเสธคำสั่ง ตอบคำถาม (รวมแบบจำกัดเวลา) และตรวจแผนก่อนเริ่ม
- ติดตามงานยาว ๆ: เป้าหมาย รายการสิ่งที่ต้องทำ คิวหรือชี้นำ (**Default send mode**) งานเบื้องหลัง ซับเอเจนต์ และ **Agent Teams** (ดูรายชื่อทีมและกระดานงานแบบอ่านอย่างเดียว)
- จัดการเซสชันและโฮสต์ง่ายขึ้น: ปักหมุด กดค้างเพื่อย้าย จัดกลุ่มตามโปรเจกต์ ดึงเพื่อรีเฟรช **Stop and archive**, **Copy session ID** และแผง **Remote Control** ในแถบข้าง
- ดูประสิทธิภาพในแท็บ **Trajectory** พร้อมแถบเวลา **Where the time went** และตัวตรวจดูบันทึก (เวลา โทเคน JSON ดิบ)
- ค้นหาด้วยช่องค้นหาเดียวกันทุกที่: เซสชัน โมเดล คำสั่ง ปลั๊กอิน งานที่ตั้งเวลาไว้ และไฟล์ในพื้นที่ทำงาน
- รับการแจ้งเตือนเมื่อเทิร์นจบ เป้าหมายเปลี่ยนสถานะ หรือรอคำตอบ พร้อมคงการเชื่อมต่อในเบื้องหลัง
- ใช้ **Workspace** เต็มรูปแบบ: ดูตัวอย่างไฟล์ (Markdown, โค้ด, diff, CSV, JSON, โน้ตบุ๊ก, HTML/SVG แบบแซนด์บ็อกซ์, PDF, รูปภาพ, วิดีโอ, เสียง, ไฟล์บีบอัด พร้อมค้นหาและบันทึกสำเนา), **Terminal** จริง และแท็บ **Browser** แยกโปรไฟล์สำหรับเปิดเซิร์ฟเวอร์ในเครื่อง
- จัดการตัว harness เอง: **Models and API keys** (รวมผู้ให้บริการกำหนดเอง OpenAI/Anthropic/Gemini ค้นหาโมเดลและตั้งค่าเริ่มต้น), **DeepSeek Account** (ลงชื่อเข้าใช้แตะครั้งเดียวสำหรับ harness ในตัว/loopback พร้อมยอดเงินโดยประมาณเป็นสกุลเงินที่สอง), **Harness settings**, ปลั๊กอิน (รวมตลาด **Discover**), ส่วนเสริมเว็บเดสก์ท็อป (`dsh-ui-sync`), งานที่ตั้งเวลาไว้ และเซสชันที่เก็บถาวร
- รองรับทุกขนาดหน้าจอ: มือถือ แท็บเล็ต จอพับ (กางแบบหนังสือและวางแบบแล็ปท็อป) และ Chromebook / หน้าต่างเดสก์ท็อป พร้อมแถบเซสชันที่ปักหมุดและปรับความกว้างได้ คีย์ลัด เมาส์ และลากวางหรือวางไฟล์ด้วย `Ctrl+V` ดู [`docs/ADAPTIVE.md`](docs/ADAPTIVE.md)
- ปรับแต่งได้เต็มที่: ดีไซน์ Ink สว่าง/มืด สีเน้น 7 สีหรือเลือกเอง ดำสนิท OLED ขนาดตัวอักษร การสั่นสัมผัสแบบทดสอบได้ และ**ธีมเทศกาล**เสริมสำหรับช่องพิมพ์ (**Winter**, **Halloween**, **Lunar New Year**)
- รองรับ 11 ภาษา (รวม RTL) และอัปเดตในแอปได้บนรุ่น GitHub (รุ่น Google Play อัปเดตผ่าน Google Play)

ดูรายละเอียดเพิ่มเติมใน[คู่มือผู้ใช้](docs/USER-GUIDE.md) (ภาษาอังกฤษ) และ[บันทึกการเปลี่ยนแปลง](CHANGELOG.md)

## ไม่ต้องใช้คอมพิวเตอร์: harness บนมือถือของคุณ (เบต้า)

| เชื่อมต่อ | ตั้งค่า | หน้า harness | โปรเจกต์ | อนุมัติ |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/images/on-device/connect.png" width="160" alt="หน้าเชื่อมต่อในโหมดเครื่องนี้ พร้อมการ์ด harness ในตัวและปุ่มตั้งค่า"> | <img src="docs/images/on-device/setup.png" width="160" alt="หน้าตั้งค่าระหว่างแตกไฟล์ พร้อมคำอธิบายว่าคำสั่งทำงานบนมือถืออย่างไร"> | <img src="docs/images/on-device/control.png" width="160" alt="หน้า harness พร้อมตัวเลือกคำสั่ง โปรเจกต์ และอัปเดต harness"> | <img src="docs/images/on-device/projects.png" width="160" alt="โปรเจกต์บนมือถือเครื่องนี้ มีรีโพที่โคลนมาแล้ว"> | <img src="docs/images/on-device/approval.png" width="160" alt="คำสั่งที่แสดงครบทั้งหมด รอให้อนุญาตหรือปฏิเสธ"> |
| ติดตั้งใหม่จะเปิดที่หน้านี้ | ดาวน์โหลด ตรวจสอบ แตกไฟล์ เริ่ม ลงชื่อเข้าใช้ | เริ่ม หยุด คำสั่ง อัปเดต พื้นที่ บันทึก | โคลน นำเข้า แชร์ และเปิดในแอปไฟล์ | ถ้าเลือกถามฉันก่อน ทุกคำสั่งจะรอคุณ |

**เบต้า** harness ในตัวเป็นของใหม่ใน 0.22.0 ทดสอบบนอีมูเลเตอร์และมือถือ Samsung หนึ่งเครื่อง จึงอาจยังใช้ไม่ได้กับทุกเครื่อง harness บนคอมพิวเตอร์ของคุณ (เครือข่ายภายใน, รีเลย์) หรือใน Termux ยังใช้ได้เหมือนเดิม

แอปรัน DeepSeek Harness ไว้ในตัวเองได้ คือระบบ Linux ขนาดเล็กที่มี Node.js และ harness ดาวน์โหลดครั้งเดียว
ตรวจสอบด้วยลายเซ็น แล้วรันด้วย `proot` เป็น harness ตัวเดียวกับที่คุณรันบนคอมพิวเตอร์ เซสชันและเครื่องมือเหมือนกัน

- **ต้องใช้อะไรบ้าง** ดาวน์โหลดประมาณ 155 MB ในครั้งแรก และใช้พื้นที่บนมือถือประมาณ 1.1 GB (ต้องว่าง 1.4 GB
  ระหว่างตั้งค่า) ระหว่างทำงาน harness ใช้หน่วยความจำประมาณ 300 ถึง 400 MB ต้องเป็นมือถือ 64 บิตที่ใช้
  Android 8.0 ขึ้นไป และมีบัญชี DeepSeek (**Sign in to DeepSeek** แตะครั้งเดียว) หรือ API key ของผู้ให้บริการโมเดล (**การตั้งค่า → Models**)
- **ทำอะไรได้** แชต เอเจนต์และซับเอเจนต์ ไฟล์และคำสั่ง shell (`git`, `node`, `npm`, `curl` และติดตั้งเพิ่มได้ด้วย
  `apt-get`) โคลนรีโพ Git และทุกอย่างที่แอปทำได้กับ harness บนคอมพิวเตอร์
- **ทำอะไรไม่ได้** รันคำสั่งใน sandbox (Android ไม่อนุญาตให้มีในแอป) เข้าถึงรูป ไฟล์ที่ดาวน์โหลด หรือแอปอื่น
  หรือรันโมเดลบนมือถือ มันคุยกับผู้ให้บริการโมเดลของคุณผ่านอินเทอร์เน็ต
- **คำสั่ง** คุณเลือกได้ว่าเมื่อเอเจนต์อยากรันคำสั่งจะให้ทำอย่างไร: **รันเลย** หรือ **ถามฉันก่อน** ซึ่งจะแสดงคำสั่ง
  ครบทั้งหมดและรอให้คุณอนุญาตหรือปฏิเสธ ไม่ว่าแบบไหน harness ก็อยู่ในแอป แต่คำสั่งใช้อินเทอร์เน็ตได้และแก้ไฟล์
  กับโปรเจกต์ของ harness เองได้
- **ไฟล์ของคุณ** โปรเจกต์อยู่ในแอป และแสดงในแอปไฟล์ของระบบในชื่อ **DSH Mobile** เปิดดู คัดลอกไฟล์เข้าออก
  หรือแชร์โปรเจกต์เป็น zip ได้
- **อัปเดต** harness เวอร์ชันใหม่มาได้โดยไม่ต้องอัปเดตแอป แอปจะบอกครั้งเดียวและติดตั้งเมื่อคุณแตะอัปเดต (หรือติดตั้ง
  เองตอนใช้ Wi-Fi ถ้าเปิดไว้) ถ้าเวอร์ชันใหม่เริ่มไม่ได้ เวอร์ชันก่อนหน้าจะกลับมาเอง ส่วนตัวแอปอัปเดตได้ที่
  **การตั้งค่า, เกี่ยวกับ** สองอย่างนี้แยกกัน
- **ให้ทำงานต่อเนื่อง** Android มักหยุดงานเบื้องหลัง หน้า harness มีรายการให้ตรวจ (การแจ้งเตือน แบตเตอรี่
  ขีดจำกัดโปรเซสเบื้องหลัง) และมือถือบางยี่ห้อต้องตั้งค่าเพิ่มเอง

คู่มือฉบับเต็มพร้อมวิธีแก้ปัญหาตามข้อความที่แอปแสดงอยู่ที่ [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md) (ภาษาอังกฤษ)

## iPhone และ iPad (เบต้า)

<p align="center">
  <img src="docs/images/releases/0.25.0/devices/ios-beta-iphone-ipad.png" alt="DSH Mobile บน iPhone และ iPad" width="100%">
</p>

**กำลังทดสอบรุ่นเบต้าสำหรับ iOS** ตั้งแต่รุ่น 0.25.0 แอปรันบน iPhone และ iPad ได้แล้ว (บน iPad แสดงรายการเซสชันคู่กับแชท) ปัจจุบันทดสอบบน iOS simulator เท่านั้น หากพบปัญหาช่วย[เปิด issue](https://github.com/sorsama/deepseek-harness-mobile/issues/new) พร้อมระบุรุ่นเครื่องและเวอร์ชัน iOS

- **ที่ใช้ได้แล้ว:** เชื่อมต่อผ่านเครือข่ายภายใน จับคู่รีเลย์ รายการเซสชัน อ่านและส่งข้อความ หยุดคำตอบ และตอบคำขออนุมัติ/คำถาม/แผน
- **ยังไม่มี:** แนบไฟล์ การตั้งค่า ตัวเลือกโมเดล/พรีเซ็ต คำสั่ง `/` ซับเอเจนต์ แท็บ Trajectory/Files พิมพ์ด้วยเสียง และการแจ้งเตือน (harness ในตัวมีเฉพาะ Android)
- **วิธีติดตั้ง:** ติดตั้ง `DSH-Mobile-<version>-unsigned.ipa` (iOS 15+) ด้วย Sideloadly หรือ AltStore ดูขั้นตอนที่ [docs/IOS.md](docs/IOS.md#installing-on-an-iphone) (Apple ID ฟรีต้องเซ็นใหม่ทุก 7 วัน)

## เริ่มต้นใช้งาน

### 1. ติดตั้งแอป

ดาวน์โหลด APK จาก [รุ่นล่าสุด](https://github.com/sorsama/deepseek-harness-mobile/releases/latest)
แล้วติดตั้ง ต้องใช้ Android 8.0 ขึ้นไป

หรือเข้าร่วม **Google Play Closed Beta** เพื่อรับอัปเดตอัตโนมัติ รุ่น Play ใช้ชื่อแพ็กเกจแยก (`com.zyphite.dshmobile` เทียบกับ `com.labteto.dshmobile` ของ GitHub) จึงติดตั้งคู่กันและแยกพื้นที่จัดเก็บได้ (ต้องจับคู่ใหม่หากย้ายรุ่น) ตามนโยบาย Google Play รุ่นนี้ไม่มี harness ในตัวและไม่มีตัวอัปเดตในแอป และใช้กล่องทิปแบบสมัครใจแทนลิงก์ GitHub Sponsors:

<p>
  <a href="https://dshm.zyphite.com/th/beta"><img alt="สมัคร Google Play Closed Beta" src="https://img.shields.io/badge/Google%20Play-Join%20Closed%20Beta-01875F?style=for-the-badge&logo=googleplay&logoColor=white"></a>
</p>

### 2. ทำให้แอปเข้าถึง harness ได้

ถ้าใช้ harness ในตัว (ด้านบน) ไม่ต้องตั้งค่าอะไรตรงนี้ เลือก **เครื่องนี้** แล้วแตะ **ตั้งค่า** ถ้าจะใช้ harness
บนคอมพิวเตอร์ ให้อ่านต่อด้านล่าง

โดยค่าเริ่มต้น harness จะรับการเชื่อมต่อจากเครื่องของมันเองเท่านั้น
ให้เลือกวิธีตั้งค่าที่ตรงกับว่ามือถือของคุณจะอยู่ที่ไหน

#### ใช้ Wi-Fi วงเดียวกับคอมพิวเตอร์

เริ่ม harness บนที่อยู่ในเครือข่ายภายในของคอมพิวเตอร์ สำหรับ
harness 0.2.1-alpha.2 ขึ้นไป:

```sh
dsh web --host 192.168.1.20
```

ใส่ที่อยู่จริงของคอมพิวเตอร์คุณแทน `192.168.1.20` แล้ว harness จะพิมพ์บรรทัดประมาณนี้ออกมา
`dsh web: http://192.168.1.20:3080/?token=…` ในแอปให้เลือก **เครือข่ายภายใน**
วางลิงก์นั้นทั้งลิงก์ลงในช่องที่อยู่ (หรือแตะปุ่มวาง) แล้วแตะ **เชื่อมต่อ** โทเคนในลิงก์จะลงชื่อเข้าใช้ให้มือถือ
และครั้งต่อไป harness นี้จะอยู่ในรายการ **ล่าสุด** ส่วน harness เวอร์ชันเก่ากว่านี้ต้องใส่แพตช์เล็ก ๆ
แทนการใช้ `--host` ดู [`harness/README.md`](harness/README.md)

#### อยู่นอกบ้าน

ติดตั้ง [dsh-relay](https://github.com/sorsama/deepseek-harness-relay)
ซึ่งเป็นปลั๊กอินของ harness ที่เพิ่มรหัสผ่าน การเข้ารหัส และการจับคู่อุปกรณ์
จากนั้นเลือก **รีเลย์** ในแอปแล้วสแกนคิวอาร์โค้ดสำหรับจับคู่ [หน้า Relay ใน wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki/Relay)
อธิบายขั้นตอนไว้ทีละขั้น

#### สาย USB หรืออีมูเลเตอร์

รัน `dsh web` บนคอมพิวเตอร์ และรัน `adb reverse tcp:3080 tcp:3080`
ในแอปให้เลือก **เครื่องนี้** แล้วลงชื่อเข้าใช้ด้วยลิงก์ที่ `dsh web` พิมพ์ออกมา

#### บนตัวมือถือเอง

เลือก **เครื่องนี้** แล้วแตะ **ตั้งค่า** แอปจะดาวน์โหลดและรัน harness เอง แล้วลงชื่อเข้าใช้ให้ ดู
[`harness/ON-DEVICE.md`](harness/ON-DEVICE.md)

ถ้าอยากใช้ Node และ harness เวอร์ชันของตัวเอง ก็รัน harness ใน [Termux](https://f-droid.org/packages/com.termux/)
ได้ด้วย (เปิด **ใช้ Termux แทน** ในหน้าเดียวกัน) และแอปเริ่ม หยุด และลงชื่อเข้าใช้ให้ได้ การติดตั้ง Node ใน Termux
ยังใช้ไม่ได้กับทุกเครื่อง อ่าน [`harness/TERMUX.md`](harness/TERMUX.md) ก่อน

#### รีเวิร์สพร็อกซี HTTPS ของคุณเอง

วางที่อยู่ `https://` ของพร็อกซีในโหมด **เครือข่ายภายใน**
พร็อกซีจะเข้ารหัสการเชื่อมต่อ แต่ไม่ได้ตรวจว่าใครเป็นคนเชื่อมต่อเข้ามา ดู
[`harness/README.md`](harness/README.md)

### 3. เริ่มทำงาน

เลือกเซสชันจากรายการ (ปัดเข้ามาจากขอบซ้าย) หรือเริ่มเซสชันใหม่
ถ้าเชื่อมต่อไม่สำเร็จ แอปจะบอกสาเหตุ และ
[หน้าการแก้ปัญหา](https://github.com/sorsama/deepseek-harness-mobile/wiki/Troubleshooting) ใน wiki
ก็จัดเรียงตามข้อความเหล่านั้น

## ชุมชนและความช่วยเหลือ

- **ถามคำถาม ขอความช่วยเหลือ และพูดคุย:** [เซิร์ฟเวอร์ Discord](https://discord.gg/KNQSuDfhYv)
- **บั๊กและคำขอฟีเจอร์:** [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues)
- **ปัญหาด้านความปลอดภัย:** แจ้งแบบส่วนตัวผ่าน[นโยบายความปลอดภัย](https://github.com/sorsama/deepseek-harness-mobile/security/policy) ไม่ใช่ใน Discord หรือ issue สาธารณะ
- **สนับสนุนโปรเจกต์:** หากแอปช่วยประหยัดเวลาได้ สามารถสนับสนุนได้ที่ [GitHub Sponsors](https://github.com/sponsors/sorsama)

## ความปลอดภัย

อ่าน [docs/SECURITY.md](docs/SECURITY.md) ก่อนเชื่อมต่อผ่านเครือข่าย
มือถือที่ลงชื่อเข้าใช้แล้วทำได้ทุกอย่างที่เอเจนต์ทำได้ และเอเจนต์รันคำสั่งบนคอมพิวเตอร์ของคุณ
ให้มองการลงชื่อเข้าใช้ว่าเท่ากับการให้สิทธิ์เข้า shell

- โหมดเครือข่ายภายในตรวจโทเคนลงชื่อเข้าใช้ แต่ไม่ได้เข้ารหัสอะไรเลย
  ใช้เฉพาะบนเครือข่ายที่คุณไว้ใจเท่านั้น
- โหมดรีเลย์เพิ่มการเข้ารหัสและใบรับรองที่ปักหมุดไว้ และใช้งานจากนอกเครือข่ายของคุณได้
- เก็บลิงก์ `dsh web` ไว้เป็นความลับ ใครก็ตามที่มีลิงก์นี้จะลงชื่อเข้าใช้ได้จนกว่า harness จะรีสตาร์ท
- harness ในตัวอยู่แต่ในแอป มองไม่เห็นรูป รายชื่อติดต่อ หรือแอปอื่น แต่คำสั่งของมันไม่มี sandbox คำสั่งใช้อินเทอร์เน็ตได้
  และแก้ไฟล์ การตั้งค่า และ API key ที่บันทึกไว้ของ harness ได้ เลือก **ถามฉันก่อน** เพื่ออ่านทุกคำสั่งก่อนรัน

## ความเข้ากันได้

DSH Mobile ทดสอบกับ **DeepSeek Harness 0.2.2-rc.5 ถึง 0.3.0-rc.4** ส่วน harness เวอร์ชันเก่าย้อนไปถึง 0.1.6 ส่วนใหญ่ยังใช้งานได้ แต่ฟีเจอร์ใหม่ ๆ ต้องใช้ harness ที่ใหม่กว่า [ตารางความเข้ากันได้](docs/COMPATIBILITY.md) บอกว่าแอปเวอร์ชันไหนใช้คู่กับ harness, runtime, `dsh-relay` และ `dsh-ui-sync` รุ่นไหน

## บิลด์จากซอร์สโค้ด

```sh
./gradlew :app:assembleGithubDebug      # debug APK (what GitHub Releases ship: updater and built-in harness)
./gradlew :app:assembleGithubRelease    # release APK, signed when the keystore environment is set
./gradlew :app:assemblePlayDebug        # the Google Play variant: no in-app updater, no built-in harness
./gradlew :core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

บิลด์ดีบักจะแสดงชื่อเป็น **DSH Mobile Debug** ส่วนวิธีบิลด์ iOS บน macOS ดูที่ [`docs/IOS.md`](docs/IOS.md#building-and-running-on-a-mac)

ถ้าจะตรวจแอปกับ harness ตัวจริง ให้บิลด์ harness จากซอร์สที่ checkout ไว้ แล้วรันชุดทดสอบ conformance (CI รันทั้ง `0.2.2-rc.5` และ `0.3.0-rc.4` ทั้งบน OkHttp และ Ktor):

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

บิลด์สำหรับปล่อยรุ่นจะเอาเลขเวอร์ชันมาจาก git tag ส่วน [CONTRIBUTING.md](CONTRIBUTING.md) อธิบายรอบการพัฒนา โครงสร้างโมดูล และขั้นตอนการปล่อยรุ่น

| พาธ | สิ่งที่อยู่ข้างใน |
|---|---|
| `app/` | แอป Android: หน้าจอ, รุ่น `github` / `play`, การเชื่อมต่อ, การแจ้งเตือน, คำแปล |
| `sharedUi/` | UI Compose Multiplatform ที่แชร์ระหว่าง Android และ iOS: ธีม, คอมโพเนนต์, เชื่อมต่อ/จับคู่, เซสชัน, แชท, โมเดล, สถานะ runtime, เลย์เอาต์แบบปรับตัว |
| `core/` | โค้ดโปรโตคอล Kotlin Multiplatform: DTOs, ไคลเอนต์ RPC/สตรีม, ทรานสปอร์ต Ktor/OkHttp/Darwin, ตั้งค่า/บัญชี/ตลาด/ui-sync/อัตราแลกเปลี่ยน, การพับรวมเหตุการณ์ |
| `iosApp/` | เชลล์ SwiftUI, ไฟล์ `project.yml` สำหรับ XcodeGen และสคริปต์บิลด์/simulator ของ iOS |
| `conformance/` | เทสต์ที่เปิด harness ตัวจริงขึ้นมา แล้วตรวจทุกการเรียกที่แอปส่งไป |
| `mock-harness/` | เซิร์ฟเวอร์ harness ปลอมและ CI fixtures |
| `tools/` | สคริปต์นักพัฒนา: `capture/`, `icons/`, `shared-strings/`, `brand/`, `play/` |
| `harness/` | คู่มือการตั้งค่าสำหรับ harness ในตัว เครือข่ายภายใน และ Termux |
| `docs/` | [สารบัญ](docs/README.md), [คู่มือผู้ใช้](docs/USER-GUIDE.md), [สถาปัตยกรรม](docs/ARCHITECTURE.md), [โปรโตคอล](docs/PROTOCOL.md), [ความเข้ากันได้](docs/COMPATIBILITY.md), [iOS](docs/IOS.md), [เลย์เอาต์](docs/ADAPTIVE.md), [Play](docs/PLAY-RELEASE.md), [ความปลอดภัย](docs/SECURITY.md) |

ปลั๊กอินรีเลย์อยู่ในที่เก็บโค้ดของตัวเองที่
[sorsama/deepseek-harness-relay](https://github.com/sorsama/deepseek-harness-relay)

## สัญญาอนุญาต

[MIT](LICENSE) รายการเนื้อหาของบุคคลที่สามที่รวมมากับแอปอยู่ใน
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) DeepSeek Harness และแบรนด์ของมันเป็นของเจ้าของ
โปรเจกต์นี้ไม่ได้มีส่วนเกี่ยวข้องกับเจ้าของดังกล่าว
