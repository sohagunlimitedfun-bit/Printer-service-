NOAPARA SYSTEM PRINT SERVICE

এটি আলাদা Android System Print Service অ্যাপ। এটি সাধারণ Android Print Framework-এর PDF print job গ্রহণ করে Bluetooth SPP ESC/POS Thermal Printer-এ প্রিন্ট পাঠায়।

ব্যবহার:
1. Android Bluetooth Settings থেকে Thermal Printer Pair করুন।
2. Noapara System Print অ্যাপ খুলে Printer নির্বাচন করুন এবং 40/50/58mm পেপার সাইজ দিয়ে Save করুন।
3. OPEN ANDROID PRINT SETTINGS চাপুন। Noapara System Print Service Enable করুন।
4. যে অ্যাপ থেকে প্রিন্ট করবেন সেখানে Share/Print > Noapara System Print নির্বাচন করুন।
5. প্রিন্টের আগে কাগজের মাপ Print dialog-এও নির্বাচন করুন।

সীমাবদ্ধতা:
- Bluetooth Classic SPP ESC/POS printer-এর জন্য। BLE-only printer সমর্থিত নয়।
- Android Print Framework-এ পাঠানো PDF-ই প্রিন্ট হবে; এটি আলাদা গ্যালারি/রসিদ এডিটর নয়।
- 203dpi thermal printer ধরে 40/50/58mm প্রস্থ সেট করা হয়েছে।
- এই ZIP-এর সোর্স তৈরি; বাস্তব printer-এ পরীক্ষা ও APK build এখনো করতে হবে।

নতুন সুবিধা: অ্যাপের মূল স্ক্রিনে “GALLERY থেকে ছবি নির্বাচন করুন” চাপলে ফোনের ছবি বেছে নেওয়া যাবে। Preview দেখার পর “ছবি প্রিন্ট করুন” চাপলে Android System Print dialog খুলবে। সেখানে Noapara System Print নির্বাচন করে Bluetooth Thermal Printer-এ পাঠান। ছবি PDF print job হিসেবে Android Print Framework দিয়ে যায়, তারপর Print Service সেটিকে ESC/POS raster-এ রূপান্তর করে।
