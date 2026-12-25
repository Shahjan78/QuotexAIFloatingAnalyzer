# Quotex AI Floating Analyzer (কম্পাইল বা টেস্ট করা হয়নি, APK নেই)

## APK তৈরি
পদ্ধতি ১ (কম্পিউটারে): Android Studio ইনস্টল করুন, ZIP আনজিপ করে ফোল্ডারটি Open করুন। JDK 17 ও Gradle 8.9 ব্যবহার করুন।
Build > Build APK(s)। ফাইল: app/build/outputs/apk/debug/app-debug.apk

পদ্ধতি ২ (GitHub): আনজিপ করা সব ফাইল (.github ফোল্ডারসহ) একটি repository-তে আপলোড করুন।
Actions > apk > Run workflow। শেষ হলে Artifacts থেকে apk ডাউনলোড করুন।

## Galaxy A14-এ ইনস্টল
1. APK ফোনে কপি করে খুলুন এবং "Install unknown apps" অনুমতি দিন।
2. অ্যাপ খুলে "ফ্লোটিং বাটন চালু করুন" চাপুন, "Appear on top" অনুমতি দিন, ফিরে এসে আবার চাপুন।
   অনুমতি ধূসর থাকলে: App info > ⋮ > Allow restricted settings।
3. স্ক্রিন ক্যাপচার অনুমতি দিন (Entire screen)।
4. Quotex খুলুন: portrait, সবুজ/লাল ক্যান্ডেল, ইন্ডিকেটর বন্ধ, ৫০+ ক্যান্ডেল দেখা যায় এমন জুম।
5. নীল AI বাটন ট্যাপ করুন। ফলাফল পরে অ্যাপে WON/LOST হিসেবে রেকর্ড করুন।

প্রথমে ডেমো অ্যাকাউন্টে পরীক্ষা করুন। অ্যাপটি পাসওয়ার্ড চায় না, ইন্টারনেট অনুমতি নেই, কোনো ট্রেড করে না।
