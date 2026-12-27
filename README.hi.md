<p align="center">
  <img src="docs/images/banner.jpg" alt="DSH Mobile, आपके फ़ोन पर DeepSeek Harness" width="100%">
</p>

<h1 align="center">DSH Mobile</h1>

<p align="center">
  अपने फ़ोन से <a href="https://github.com/deepseek-ai/deepseek-harness">DeepSeek Harness</a> चलाने के लिए एक Android ऐप (अब iPhone और iPad बीटा के साथ)।
</p>

<p align="center">
  <a href="https://dshm.zyphite.com"><img alt="Website" src="https://img.shields.io/badge/website-dshm.zyphite.com-4176E6?style=flat-square"></a>
  <a href="https://dshm.zyphite.com/hi/beta"><img alt="Google Play क्लोज़्ड बीटा" src="https://img.shields.io/badge/Google%20Play-closed%20beta-01875F?style=flat-square&logo=googleplay&logoColor=white"></a>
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
  <b>हिन्दी</b> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.th.md">ไทย</a>
</p>

DeepSeek Harness एक AI कोडिंग एजेंट है जो आपके कंप्यूटर पर चलता है और जिसका एक वेब इंटरफ़ेस है।
DSH Mobile उस harness से जुड़ता है और आपको वही नियंत्रण एक नेटिव Android ऐप में देता है। आप
अपनी डेस्क पर कोई काम शुरू कर सकते हैं, और फिर फ़ोन से उस पर नज़र रख सकते हैं, उसके सवालों के
जवाब दे सकते हैं और उसकी कमांड को मंज़ूरी दे सकते हैं।

आपको कंप्यूटर की ज़रूरत नहीं है। ज़्यादातर Android फ़ोन पर ऐप खुद harness चला सकता है: एक बार
**सेट अप करें** पर टैप करें और फ़ोन के पास अपना harness होगा। अगर आप पहले से कंप्यूटर पर harness
चलाते हैं, तो ऐप उससे भी जुड़ सकता है, अपने Wi-Fi पर या relay के ज़रिए कहीं से भी।

यह एक अनौपचारिक ऐप है, जिसे समुदाय ने बनाया है।

[प्रोजेक्ट साइट](https://dshm.zyphite.com) पर एक पेज में परिचय है, और [दस्तावेज़ सूचकांक](docs/README.md) तथा [उपयोगकर्ता गाइड](docs/USER-GUIDE.md) (अंग्रेज़ी) में सभी स्क्रीन, सेटअप और डेवलपर संदर्भ दिए गए हैं (देखें [wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki))।

सवाल है, कहीं अटक गए हैं, या बस बातचीत करनी है? [Discord](https://discord.gg/KNQSuDfhYv) से जुड़ें।

## स्क्रीनशॉट

| कनेक्ट करें | चैट | ट्रैजेक्टरी | विवरण |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/home.png" width="200" alt="कनेक्ट स्क्रीन, जिसके पता फ़ील्ड में harness का पता भरा है"> | <img src="docs/images/chat.png" width="200" alt="एक जवाब स्ट्रीम हो रहा है, ऊपर की बार में 'काम जारी' लिखा है और रोकें बटन दिख रहा है"> | <img src="docs/images/trajectory.png" width="200" alt="ट्रैजेक्टरी टैब, जिसमें पहले टर्न की हर टूल कॉल की सूची है"> | <img src="docs/images/session-info.png" width="200" alt="विवरण पैनल, जिसमें सेशन, उसका मॉडल, संदर्भ का उपयोग और गतिविधि दिख रही है"> |
| harness जो लिंक प्रिंट करता है उसे पेस्ट करें, और आप कनेक्ट होकर साइन इन हो जाते हैं। | जवाब स्ट्रीम होकर आते हैं। टूल कॉल एक पंक्ति में सिमट जाती हैं, जिसे आप खोल सकते हैं। | हर टूल कॉल, टर्न दर टर्न। | सेशन का मॉडल, संदर्भ, लक्ष्य, प्लान मोड और बैकग्राउंड कार्य। |

| उप-एजेंट | टर्मिनल | सेशन | प्रीव्यू |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/subagent.png" width="200" alt="एक उप-एजेंट का ट्रांसक्रिप्ट, उसके नतीजे और आगे का संदेश लिखने के लिए एक बॉक्स"> | <img src="docs/images/terminal.png" width="200" alt="harness वाले कंप्यूटर पर एक टर्मिनल, जिसमें टेस्ट रन पास होता दिख रहा है"> | <img src="docs/images/sessions.png" width="200" alt="आख़िरी अपडेट के हिसाब से लगे सेशन, जिनमें एक कार्ड उस सेशन का है जिसे आपकी ज़रूरत है, एक चलता हुआ सेशन और तारीख़ के शीर्षक हैं"> | <img src="docs/images/preview.png" width="200" alt="पूरे प्रीव्यू में एक README, जो GitHub की तरह दिख रहा है, जिसमें बैज, टेबल और कोड ब्लॉक है"> |
| देखें कि उप-एजेंट ने क्या किया, और उसे आगे का संदेश भेजें। | harness वाले कंप्यूटर पर एक असली shell। | एक नज़र में देखें कि क्या चल रहा है और किसे आपकी ज़रूरत है। आख़िरी अपडेट से क्रम में लगाएँ, प्रोजेक्ट के हिसाब से ग्रुप करें या अपना क्रम बनाएँ। | README वैसा ही दिखता है जैसा GitHub पर, अपनी पूरी स्क्रीन पर। |

| दिखावट | रंग चुनने वाला | लाइट थीम | डार्क थीम |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/appearance.png" width="200" alt="दिखावट की सेटिंग, जिसमें अपनी पसंद का एक्सेंट रंग, टेक्स्ट साइज़ और हैप्टिक विकल्प दिख रहे हैं"> | <img src="docs/images/accent-picker.png" width="200" alt="रंग चुनने वाला, जिसमें रंग की पट्टी, चमक का क्षेत्र और hex फ़ील्ड है"> | <img src="docs/images/light.png" width="200" alt="लाइट थीम में चैट"> | <img src="docs/images/dark.png" width="200" alt="डार्क थीम में चैट"> |
| सात एक्सेंट रंग या अपनी पसंद का कोई भी रंग, और हैप्टिक फ़ीडबैक जिसे आप आज़मा सकते हैं। | पट्टी और रंग-क्षेत्र से रंग चुनें, या hex कोड लिखें। | लाइट थीम, कागज़ जैसे गर्म रंग के साथ। | डार्क थीम, या सिस्टम के हिसाब से। |

## आप क्या कर सकते हैं

- एजेंट से चैट करें। जवाब अपनी रीज़निंग, कोड ब्लॉक और टूल कॉल के साथ स्ट्रीम होते हैं। फ़ोटो और फ़ाइलें अटैच करें, `@` से फ़ाइलें और सेशन जोड़ें, `/` से कमांड व स्किल चलाएँ। बिना सेशन खुले कंपोज़र पर टैप करने से सेशन खुलता है और कीबोर्ड फोकस होता है।
- Android पर फ़ोन की अपनी स्पीच रिकग्निशन सेवा से डिक्टेट करें (ऑफ़लाइन मॉडल को प्राथमिकता, 11 भाषाएँ, कीबोर्ड से `Ctrl+M`; ऑडियो harness को नहीं भेजा जाता)।
- विवरण का स्तर चुनें: चार **Work steps** स्तर (**Compact**, **Standard**, **Detailed**, **Fully expanded**), फ़ुल-स्क्रीन सर्चेबल आउटपुट व्यूअर, **Auto-translate thought process**, विफल टर्न पर **Retry** (`0.2.2-rc.2+`) और **Rewind** (`dsh-rewind-plugin` के साथ)।
- किसी संदेश, टूल कॉल या फ़ाइल को दबाकर रखें (डेस्कटॉप पर राइट-क्लिक करें): कॉपी करें, संदेश सुधारकर दोबारा भेजें, फ़ाइल को अगले संदेश में जोड़ें, रॉ JSON देखें या रिवाइंड करें। टेक्स्ट सेलेक्शन हटाने के लिए बाहर टैप करें।
- एजेंट की ज़रूरत का जवाब दें: कमांड की मंज़ूरी/अस्वीकृति, सवालों के जवाब (टाइम्ड सवालों सहित), और प्लान समीक्षा।
- लंबे काम पर नज़र रखें: लक्ष्य, कार्य सूचियाँ, कतार/स्टीयर संदेश (**Default send mode**), बैकग्राउंड कार्य, सबएजेंट और **Agent Teams** (रीड-ओनली रोस्टर व टास्क बोर्ड)।
- सेशन और होस्ट आसानी से सँभालें: पिन, होल्ड करके मूव, प्रोजेक्ट ग्रुपिंग, पुल-टू-रिफ्रेश, **Stop and archive**, **Copy session ID**, और साइडबार की **Remote Control** शीट।
- **Trajectory** टैब में **Where the time went** टाइमिंग बार और रिकॉर्ड इंस्पेक्टर (समय, टोकन, रॉ JSON) देखें।
- हर जगह एक ही सर्च बॉक्स से खोजें: सेशन, मॉडल, कमांड, प्लगइन, शेड्यूल्ड कार्य और वर्कस्पेस फ़ाइलें।
- टर्न पूरा होने, लक्ष्य की स्थिति बदलने या जवाब की प्रतीक्षा होने पर सूचना पाएँ; कनेक्शन बैकग्राउंड में बना रहता है।
- पूरा **Workspace** इस्तेमाल करें: फ़ाइल प्रीव्यू (Markdown, कोड, diff, CSV, JSON, नोटबुक, सैंडबॉक्स HTML/SVG, PDF, इमेज, वीडियो, ऑडियो, आर्काइव — खोज व **Save a copy** के साथ), असली **Terminal**, और आइसोलेटेड **Browser** टैब।
- harness को ऐप से ही मैनेज करें: **Models and API keys** (कस्टम OpenAI/Anthropic/Gemini प्रोवाइडर, मॉडल डिस्कवरी और डिफ़ॉल्ट सहित), **DeepSeek Account** (बिल्ट-इन व लूपबैक harness के लिए वन-टैप साइन-इन और वैकल्पिक दूसरी मुद्रा में बैलेंस अनुमान), **Harness settings**, प्लगइन (**Discover** मार्केट सहित), डेस्कटॉप UI ऐड-ऑन (`dsh-ui-sync`), शेड्यूल्ड कार्य और संग्रहित सेशन।
- हर स्क्रीन पर फिट: फ़ोन, टैबलेट, फ़ोल्डेबल (बुक व टेबलटॉप हिंज) और Chromebook / डेस्कटॉप विंडो — पिन/रिसाइज़ करने योग्य साइडबार, कीबोर्ड शॉर्टकट, माउस होवर/राइट-क्लिक और ड्रैग-ड्रॉप / `Ctrl+V` अटैचमेंट के साथ। देखें [`docs/ADAPTIVE.md`](docs/ADAPTIVE.md)।
- ऐप को अपने अनुसार ढालें: Ink लाइट/डार्क, सात एक्सेंट प्रीसेट या कस्टम रंग, OLED ट्रू ब्लैक, टेक्स्ट साइज़, हैप्टिक टेस्टर और वैकल्पिक **Festive themes** (**Winter**, **Halloween**, **Lunar New Year**)।
- अंग्रेज़ी, चीनी, हिन्दी, स्पेनिश, फ़्रेंच, अरबी, बांग्ला, पुर्तगाली, रूसी, उर्दू या थाई में इस्तेमाल करें (RTL समर्थन सहित)।
- GitHub बिल्ड में ऐप के अंदर से ही अपडेट करें (Google Play बिल्ड Google Play के माध्यम से अपडेट होता है)।

विवरण के लिए [उपयोगकर्ता गाइड](docs/USER-GUIDE.md) और बदलावों के लिए [चेंजलॉग](CHANGELOG.md) देखें।

## कंप्यूटर की ज़रूरत नहीं: आपके फ़ोन पर harness (बीटा)

| कनेक्ट | सेट अप | harness पेज | प्रोजेक्ट | मंज़ूरी |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/images/on-device/connect.png" width="160" alt="यह फ़ोन मोड में कनेक्ट स्क्रीन, बिल्ट-इन harness कार्ड और सेट अप बटन के साथ"> | <img src="docs/images/on-device/setup.png" width="160" alt="सेट अप पेज, अनपैक करते हुए, साथ में फ़ोन पर कमांड कैसे चलती हैं इसकी जानकारी"> | <img src="docs/images/on-device/control.png" width="160" alt="harness पेज, कमांड का चुनाव, प्रोजेक्ट और harness अपडेट के साथ"> | <img src="docs/images/on-device/projects.png" width="160" alt="इस फ़ोन पर प्रोजेक्ट, एक क्लोन की गई रिपॉज़िटरी के साथ"> | <img src="docs/images/on-device/approval.png" width="160" alt="एक कमांड, पूरी दिखाई गई, अनुमति या मना करने के इंतज़ार में"> |
| नया इंस्टॉल यहीं खुलता है। | डाउनलोड, जाँच, अनपैक, शुरू, साइन इन। | शुरू, बंद, कमांड, अपडेट, स्टोरेज, लॉग। | क्लोन, इम्पोर्ट, शेयर और Files में खोलें। | पहले मुझसे पूछें चुनने पर हर कमांड आपका इंतज़ार करती है। |

**बीटा।** बिल्ट-इन harness 0.22.0 में नया है और इसे एम्युलेटर और एक Samsung फ़ोन पर परखा गया है, इसलिए हो सकता है यह अभी हर फ़ोन पर काम न करे। आपके कंप्यूटर पर (लोकल नेटवर्क, रिले) या Termux में चलने वाला harness पहले की तरह काम करता है।

ऐप DeepSeek Harness को अपने अंदर ही चला सकता है: Node.js और harness वाला एक छोटा Linux सिस्टम, जो एक बार
डाउनलोड होता है, हस्ताक्षर से जाँचा जाता है और `proot` से चलता है। यह वही harness है जो आप कंप्यूटर पर
चलाते, वही सेशन और वही टूल।

- **कितना लगता है।** पहली बार लगभग 155 MB डाउनलोड, और फ़ोन पर लगभग 1.1 GB (सेट अप के दौरान 1.4 GB
  ख़ाली जगह)। चलते समय harness लगभग 300 से 400 MB मेमोरी लेता है। Android 8.0 या नए वाला 64-बिट फ़ोन
  चाहिए, और या तो DeepSeek खाता (वन-टैप **Sign in to DeepSeek**) या किसी मॉडल प्रोवाइडर की API key (**सेटिंग्स → Models**)।
- **क्या कर सकता है।** चैट, एजेंट और सबएजेंट, फ़ाइलें और shell कमांड (`git`, `node`, `npm`, `curl`, बाकी
  `apt-get` से), Git रिपॉज़िटरी क्लोन करना, और वह सब जो ऐप कंप्यूटर वाले harness के साथ करता है।
- **क्या नहीं कर सकता।** sandbox में कमांड चलाना (Android ऐप के अंदर sandbox की अनुमति नहीं देता), आपकी
  फ़ोटो, डाउनलोड या दूसरे ऐप तक पहुँचना, या फ़ोन पर मॉडल चलाना। यह इंटरनेट से आपके मॉडल प्रोवाइडर से बात करता है।
- **कमांड।** एजेंट कमांड चलाना चाहे तो क्या हो, यह आप चुनते हैं: **चला दें**, या **पहले मुझसे पूछें**, जिसमें
  हर कमांड पूरी दिखती है और अनुमति या मना करने का इंतज़ार करती है। दोनों में harness ऐप के अंदर रहता है;
  कमांड इंटरनेट इस्तेमाल कर सकती है और harness की अपनी फ़ाइलें और प्रोजेक्ट बदल सकती है।
- **आपकी फ़ाइलें।** प्रोजेक्ट ऐप में रहते हैं और सिस्टम के Files ऐप में **DSH Mobile** के नाम से दिखते हैं,
  ताकि आप उन्हें खोल सकें, फ़ाइलें अंदर-बाहर कॉपी कर सकें, या प्रोजेक्ट zip के रूप में शेयर कर सकें।
- **अपडेट।** harness के नए वर्शन ऐप अपडेट के बिना आते हैं: ऐप एक बार बताता है और आपके अपडेट पर टैप करने
  पर इंस्टॉल करता है (या चालू करने पर Wi-Fi पर खुद)। नया वर्शन शुरू न हो तो पिछला वापस आ जाता है। ऐप खुद
  **सेटिंग्स, ऐप के बारे में** से अपडेट होता है। दोनों अलग हैं।
- **चालू रखना।** Android बैकग्राउंड काम रोक देता है। harness पेज पर एक चेकलिस्ट है (नोटिफ़िकेशन, बैटरी,
  बैकग्राउंड प्रोसेस की सीमा), और कुछ फ़ोन कंपनियों को अपनी अलग सेटिंग चाहिए।

पूरी गाइड, ऐप के संदेशों के हिसाब से समस्या समाधान के साथ, [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md)
(अंग्रेज़ी में) में है।

## iPhone और iPad (बीटा)

<p align="center">
  <img src="docs/images/releases/0.25.0/devices/ios-beta-iphone-ipad.png" alt="iPhone और iPad पर DSH Mobile" width="100%">
</p>

**हम iOS बीटा की जाँच कर रहे हैं।** 0.25.0 से ऐप iPhone और iPad पर भी चलता है (iPad में सेशन सूची और चैट साथ दिखते हैं)। अब तक केवल iOS सिम्युलेटर में जाँच हुई है, इसलिए कृपया डिवाइस और iOS संस्करण के साथ [issue खोलें](https://github.com/sorsama/deepseek-harness-mobile/issues/new)।

- **काम करता है:** लोकल नेटवर्क कनेक्शन, रिले पेयरिंग, सेशन सूची, चैट पढ़ना/भेजना, जवाब रोकना और मंज़ूरी/सवाल/प्लान उत्तर।
- **अभी नहीं:** अटैचमेंट, सेटिंग्स, मॉडल/प्रीसेट पिकर, स्लैश कमांड, सबएजेंट, Trajectory व Files टैब, डिक्टेशन और सूचनाएँ। बिल्ट-इन harness केवल Android पर है।
- **इंस्टॉल:** Sideloadly या AltStore से `DSH-Mobile-<version>-unsigned.ipa` (iOS 15+) साइडलोड करें — देखें [docs/IOS.md](docs/IOS.md#installing-on-an-iphone) (मुफ़्त Apple ID पर हर 7 दिन में दोबारा साइन करना होगा)।

## शुरुआत करें

### 1. ऐप इंस्टॉल करें

[नवीनतम रिलीज़](https://github.com/sorsama/deepseek-harness-mobile/releases/latest) से APK डाउनलोड करें
और उसे इंस्टॉल करें। इसके लिए Android 8.0 या उससे नया संस्करण चाहिए।

या अपने आप अपडेट पाने के लिए **Google Play क्लोज़्ड बीटा** में शामिल हों। Play बिल्ड का पैकेज ID अलग (`com.zyphite.dshmobile`, GitHub का `com.labteto.dshmobile`) है, इसलिए यह GitHub APK के साथ-साथ अलग स्टोरेज में इंस्टॉल होता है (स्विच करते समय फिर से पेयर करें)। Play नीति के कारण इसमें बिल्ट-इन harness और इन-ऐप अपडेटर नहीं हैं, और GitHub Sponsors की जगह वैकल्पिक टिप जार है:

<p>
  <a href="https://dshm.zyphite.com/hi/beta"><img alt="Google Play क्लोज़्ड बीटा में शामिल हों" src="https://img.shields.io/badge/Google%20Play-Join%20Closed%20Beta-01875F?style=for-the-badge&logo=googleplay&logoColor=white"></a>
</p>

### 2. harness तक पहुँच बनाएँ

बिल्ट-इन harness (ऊपर) के साथ यहाँ कुछ सेट नहीं करना: **यह फ़ोन** चुनें और **सेट अप करें** पर टैप करें।
कंप्यूटर वाले harness के लिए आगे पढ़ें।

डिफ़ॉल्ट रूप से harness सिर्फ़ अपने ही कंप्यूटर पर सुनता है। आपका फ़ोन जहाँ होगा, उसके हिसाब से
सेटअप चुनें।

#### कंप्यूटर वाले Wi-Fi पर ही

harness को कंप्यूटर के लोकल नेटवर्क पते पर चालू करें।
harness 0.2.1-alpha.2 और उससे नए संस्करणों पर:

```sh
dsh web --host 192.168.1.20
```

`192.168.1.20` की जगह अपने कंप्यूटर का असली पता डालें। harness एक लाइन प्रिंट करता है, जैसे
`dsh web: http://192.168.1.20:3080/?token=…`। ऐप में **लोकल नेटवर्क** चुनें, वह पूरा लिंक पता
फ़ील्ड में पेस्ट करें (या पेस्ट करें बटन पर टैप करें), और **कनेक्ट करें** पर टैप करें। लिंक में
मौजूद टोकन फ़ोन को साइन इन कर देता है, और अगली बार के लिए harness **हाल के** में दिखने लगता है।
पुराने harness संस्करणों में `--host` की जगह एक छोटा पैच लगाना पड़ता है; देखें [`harness/README.md`](harness/README.md)।

#### घर से दूर

[dsh-relay](https://github.com/sorsama/deepseek-harness-relay) इंस्टॉल करें। यह एक
harness प्लगइन है जो पासवर्ड, एन्क्रिप्शन और डिवाइस पेयरिंग जोड़ता है। फिर ऐप में **रिले** चुनें
और पेयरिंग QR कोड स्कैन करें। wiki का [Relay पेज](https://github.com/sorsama/deepseek-harness-mobile/wiki/Relay)
इसे कदम दर कदम समझाता है।

#### USB केबल या एमुलेटर

कंप्यूटर पर `dsh web` और `adb reverse tcp:3080 tcp:3080` चलाएँ।
ऐप में **यह फ़ोन** चुनें और `dsh web` ने जो लिंक प्रिंट किया था, उससे साइन इन करें।

#### खुद फ़ोन पर

**यह फ़ोन** चुनें और **सेट अप करें** पर टैप करें: ऐप खुद harness डाउनलोड करके चलाता है, फिर साइन इन
करता है। देखें [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md)।

अगर आप अपने Node और harness वर्शन चाहते हैं, तो harness [Termux](https://f-droid.org/packages/com.termux/)
में भी चल सकता है (उसी स्क्रीन पर **इसके बजाय Termux इस्तेमाल करें** खोलें), और ऐप उसे चालू-बंद कर सकता है
और साइन इन कर सकता है। Termux में Node सेट करना अभी हर डिवाइस पर काम नहीं करता; पहले
[`harness/TERMUX.md`](harness/TERMUX.md) पढ़ें।

#### आपका अपना HTTPS रिवर्स प्रॉक्सी

**लोकल नेटवर्क** मोड में उसका `https://` पता पेस्ट करें। प्रॉक्सी
कनेक्शन को एन्क्रिप्ट करता है, पर यह नहीं जाँचता कि कनेक्ट कौन कर रहा है। देखें
[`harness/README.md`](harness/README.md)।

### 3. काम शुरू करें

सूची से कोई सेशन चुनें (बाएँ किनारे से अंदर की ओर स्वाइप करें) या नया सेशन शुरू करें। अगर कनेक्शन
विफल होता है, तो ऐप उसकी वजह बताता है, और wiki का
[समस्या-निवारण पेज](https://github.com/sorsama/deepseek-harness-mobile/wiki/Troubleshooting) इन्हीं
संदेशों के हिसाब से बना है।

## समुदाय और मदद

- **सवाल, मदद और बातचीत:** [Discord सर्वर](https://discord.gg/KNQSuDfhYv)।
- **बग और नए फ़ीचर के सुझाव:** [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues)।
- **सुरक्षा से जुड़ी समस्याएँ:** इन्हें Discord पर या सार्वजनिक issue में नहीं, बल्कि [सिक्योरिटी पॉलिसी](https://github.com/sorsama/deepseek-harness-mobile/security/policy) के ज़रिए निजी तौर पर बताएँ।
- **प्रोजेक्ट का समर्थन करें:** [GitHub Sponsors](https://github.com/sponsors/sorsama) पर प्रायोजित करें।

## सुरक्षा

नेटवर्क पर कनेक्ट करने से पहले [docs/SECURITY.md](docs/SECURITY.md) पढ़ें। साइन इन किया हुआ फ़ोन
वह सब कर सकता है जो एजेंट कर सकता है, और एजेंट आपके कंप्यूटर पर कमांड चलाता है। किसी को साइन इन
करने देना वैसा ही समझें जैसे उसे shell की पहुँच देना।

- लोकल नेटवर्क मोड साइन-इन टोकन जाँचता है, पर कुछ भी एन्क्रिप्ट नहीं करता। इसे सिर्फ़ ऐसे
  नेटवर्क पर इस्तेमाल करें जिस पर आपको भरोसा हो।
- रिले मोड एन्क्रिप्शन और पिन किया हुआ सर्टिफ़िकेट जोड़ता है, और आपके नेटवर्क के बाहर से भी काम करता है।
- `dsh web` लिंक किसी को न दें। जिसके पास भी यह लिंक है, वह harness के दोबारा शुरू होने तक साइन इन कर सकता है।
- बिल्ट-इन harness ऐप के अंदर रहता है और आपकी फ़ोटो, संपर्क या दूसरे ऐप नहीं देख सकता, लेकिन उसकी कमांड के
  लिए कोई sandbox नहीं है: कमांड इंटरनेट इस्तेमाल कर सकती है और harness की अपनी फ़ाइलें, सेटिंग्स और सेव की
  गई API keys बदल सकती है। हर कमांड चलने से पहले पढ़ने के लिए **पहले मुझसे पूछें** चुनें।

## संगतता

DSH Mobile को **DeepSeek Harness 0.2.2-rc.5 से 0.3.0-rc.4** तक टेस्ट किया गया है। 0.1.6 तक के पुराने harness संस्करण भी ज़्यादातर काम करते हैं, लेकिन नई सुविधाओं के लिए नया harness चाहिए। [संगतता तालिका](docs/COMPATIBILITY.md) बताती है कि ऐप का कौन सा संस्करण किस harness, रनटाइम, `dsh-relay` और `dsh-ui-sync` के साथ चलता है।

## सोर्स से बिल्ड करना

```sh
./gradlew :app:assembleGithubDebug      # debug APK (what GitHub Releases ship: updater and built-in harness)
./gradlew :app:assembleGithubRelease    # release APK, signed when the keystore environment is set
./gradlew :app:assemblePlayDebug        # the Google Play variant: no in-app updater, no built-in harness
./gradlew :core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

डीबग बिल्ड **DSH Mobile Debug** के नाम से दिखते हैं। macOS पर iOS बिल्ड के लिए [`docs/IOS.md`](docs/IOS.md#building-and-running-on-a-mac) देखें।

ऐप को असली harness के साथ जाँचने के लिए, harness का एक checkout बिल्ड करें और कन्फ़ॉर्मेंस सूट चलाएँ (CI में `0.2.2-rc.5` और `0.3.0-rc.4` दोनों पर OkHttp और Ktor के साथ):

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

रिलीज़ बिल्ड अपना संस्करण git टैग से लेते हैं। [CONTRIBUTING.md](CONTRIBUTING.md) में डेवलपमेंट लूप, मॉड्यूल की संरचना और रिलीज़ के चरण दिए गए हैं।

| पथ | क्या है |
|---|---|
| `app/` | Android ऐप: स्क्रीन, `github` / `play` फ़्लेवर, कनेक्शन, सूचनाएँ, अनुवाद |
| `sharedUi/` | Android व iOS द्वारा साझा Compose Multiplatform UI: थीम, कंपोनेंट, कनेक्ट/पेयर, सेशन सूची, चैट, मॉडल, रनटाइम स्टेट, एडाप्टिव शेल |
| `core/` | Kotlin Multiplatform प्रोटोकॉल कोड: वायर टाइप, RPC/स्ट्रीम, Ktor/OkHttp/Darwin ट्रांसपोर्ट, सेटिंग्स/अकाउंट/मार्केट/ui-sync/रेट लॉजिक, इवेंट फ़ोल्ड |
| `iosApp/` | SwiftUI शेल, XcodeGen `project.yml` और iOS बिल्ड/सिम्युलेटर स्क्रिप्ट |
| `conformance/` | टेस्ट जो एक असली harness चालू करते हैं और ऐप की हर कॉल को जाँचते हैं |
| `mock-harness/` | टेस्ट के लिए नकली harness सर्वर और CI फ़िक्स्चर |
| `tools/` | डेवलपर स्क्रिप्ट: `capture/`, `icons/`, `shared-strings/`, `brand/`, `play/` |
| `harness/` | बिल्ट-इन harness, लोकल नेटवर्क और Termux के लिए सेटअप गाइड |
| `docs/` | [सूचकांक](docs/README.md), [उपयोगकर्ता गाइड](docs/USER-GUIDE.md), [आर्किटेक्चर](docs/ARCHITECTURE.md), [प्रोटोकॉल](docs/PROTOCOL.md), [संगतता](docs/COMPATIBILITY.md), [iOS](docs/IOS.md), [एडाप्टिव](docs/ADAPTIVE.md), [Play रिलीज़](docs/PLAY-RELEASE.md), [सुरक्षा](docs/SECURITY.md) |

रिले प्लगइन अपनी अलग रिपॉज़िटरी में है:
[sorsama/deepseek-harness-relay](https://github.com/sorsama/deepseek-harness-relay)।

## लाइसेंस

[MIT](LICENSE)। ऐप के साथ शामिल तीसरे पक्ष की सामग्री
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) में सूचीबद्ध है। DeepSeek Harness और उसका ब्रांड उनके
मालिकों का है। यह प्रोजेक्ट उनसे संबद्ध नहीं है।
