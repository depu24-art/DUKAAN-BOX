# दुकान साउंडबॉक्स (Android)

PhonePe, Google Pay, Paytm, BHIM ki notification padhkar paisa aate hi Hindi mein bolta hai:
"फोनपे पर पाँच सौ रुपये प्राप्त हुए".

Sab kuch phone ke andar chalta hai. Koi server, koi payment gateway, koi account nahi chahiye.

## Free mein APK banana (GitHub, 5 minute)

1. github.com par free account banao.
2. Naya repository banao (jaise `dukaan-soundbox`), public rakho.
3. Is folder ki saari files us repository mein upload karo (`.github` folder samet).
4. Repository ke **Actions** tab mein jao, "APK banao" workflow chalne do (3-5 minute). Na chale to "Run workflow" dabao.
5. Khatam hone par repository ke **Releases** section mein `dukaan-soundbox.apk` milega. Ye hi tumhara free download link hai. Link kisi ko bhi bhej sakte ho.

## Phone mein install

1. APK download karo aur kholo. "Unknown source se install" ki ijazat do.
2. App kholo, **"सूचना की अनुमति दें"** dabao aur list mein "दुकान साउंडबॉक्स" ko ON karo.
3. Android 13 ya naya ho aur switch grey ho to: Settings > Apps > दुकान साउंडबॉक्स > teen dot (upar kone) > **Allow restricted settings**, phir wapas ON karo.
4. Settings mein is app ki battery **Unrestricted** kar do, nahi to phone ise band kar dega.
5. "टेस्ट" button se awaaz check karo. "हिंदी आवाज़ नहीं मिली" dikhe to phone Settings > Text-to-speech mein Hindi voice download karo.

## Dhyan rakhne wali baatein

* Ye app notification padhta hai. Phone mein PhonePe/GPay/Paytm ki notification band nahi honi chahiye.
* App sirf "received / credited / ने आपको भेजे" jaise message par bolta hai. "You paid", cashback ya failed message par chup rehta hai.
* Notification ka text har app aur version mein alag ho sakta hai. Koi payment na bole to "सभी ऐप की सूचना सुनें" ON karo, aur mujhe notification ka text bhejo, parser mein theek kar dunga.
* Payment ki list sirf is phone mein save hoti hai. Ye tumhara bank statement nahi hai, hisaab ke liye apna UPI app ya bank dekho.
* `release.jks` aur uska password code mein hi hai, kyunki ye apni dukaan ke sideload ke liye hai. Play Store par daalna ho to nayi private key banao.

