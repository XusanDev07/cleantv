// Generates islomuz-2027.txt: islom.uz parameters (adhan-js 4.4.6 "Other", 15.5/15.5, Hanafi, Shom = maghrib + 4 min, UTC+5).
// Run: npm i adhan@4.4.6 && TZ=Asia/Tashkent node islomuz-ref.js ./node_modules/adhan > islomuz-2027.txt
const adhan = require(process.argv[2]);
const p = adhan.CalculationMethod.Other(); p.fajrAngle = 15.5; p.ishaAngle = 15.5; p.madhab = adhan.Madhab.Hanafi;
const c = new adhan.Coordinates(41.2995, 69.2401);
const f = d => { const t = new Date(d.getTime() + 5 * 3600e3); return String(t.getUTCHours()).padStart(2, "0") + ":" + String(t.getUTCMinutes()).padStart(2, "0"); };
for (let day = new Date(2027, 0, 1); day.getFullYear() === 2027; day.setDate(day.getDate() + 1)) {
  const t = new adhan.PrayerTimes(c, new Date(day), p);
  console.log(`${day.getFullYear()}-${String(day.getMonth()+1).padStart(2,"0")}-${String(day.getDate()).padStart(2,"0")}`, f(t.fajr), f(t.sunrise), f(t.dhuhr), f(t.asr), f(new Date(t.maghrib.getTime() + 240e3)), f(t.isha));
}
