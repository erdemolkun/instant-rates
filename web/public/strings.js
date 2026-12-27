// The page's texts. The Turkish and English ones match the app's strings.xml where it has them.

const en = {
  appName: 'Instant Currencies',
  sources: 'Sources',
  selectSources: 'Select Sources',
  atLeastOneSource: 'Select at least one source.',
  interval: 'Time Interval',
  selectInterval: 'Select Update Interval',
  theme: 'Theme',
  themes: { system: 'System default', light: 'Light', dark: 'Dark' },
  buy: 'Buy',
  sell: 'Sell',
  back: 'Back',
  apply: 'Apply',
  dismiss: 'Dismiss',
  seconds: (n) => (n === 60 ? '1 min' : `${n} secs`),
  updateInterval: (interval) => `Data update interval ${interval}`,
  updatedAt: (time) => `Updated ${time}`,
  loading: 'Loading rates…',
  savedRates: 'Last known rates, updating…',
  offline: 'The rates server can’t be reached. Trying again soon.',
  noProvider: 'None of your sources has this rate.',
  chooseSources: 'Choose sources',
  noData: 'No rates yet. The chart fills in while this page is open.',
  rateTypes: { USD: 'Dollar', EUR: 'Euro', ONS_TRY: 'Gold (gram)', EUR_USD: 'Euro / Dollar', ONS: 'Gold (ounce)' },
  charts: {
    USD: 'Dollar / TL Graph',
    EUR: 'Euro / TL Graph',
    ONS_TRY: 'Gold (gram) / TL Graph',
    EUR_USD: 'Euro / Dollar Graph',
    ONS: 'Ons / Dollar Graph',
  },
};

const tr = {
  appName: 'Anlık Kurlar',
  sources: 'Kaynaklar',
  selectSources: 'Kaynakları Seç',
  atLeastOneSource: 'En az bir kaynak seçmelisiniz',
  interval: 'Zaman Aralığı',
  selectInterval: 'Güncelleme Sıklığını Seçiniz',
  theme: 'Tema',
  themes: { system: 'Sistem varsayılanı', light: 'Açık', dark: 'Koyu' },
  buy: 'Alış',
  sell: 'Satış',
  back: 'Geri',
  apply: 'Uygula',
  dismiss: 'Kapat',
  seconds: (n) => (n === 60 ? '1 dk' : `${n} sn`),
  updateInterval: (interval) => `Veri yenileme sıklığı ${interval}`,
  updatedAt: (time) => `Son güncelleme ${time}`,
  loading: 'Kurlar yükleniyor…',
  savedRates: 'Son bilinen kurlar, yenileniyor…',
  offline: 'Kur sunucusuna ulaşılamıyor. Birazdan yeniden denenecek.',
  noProvider: 'Seçtiğiniz kaynaklarda bu kur yok.',
  chooseSources: 'Kaynak seçin',
  noData: 'Henüz kur yok. Grafik bu sayfa açıkken dolar.',
  rateTypes: { USD: 'Dolar', EUR: 'Avro', ONS_TRY: 'Altın (gram)', EUR_USD: 'Avro / Dolar', ONS: 'Altın (ons)' },
  charts: {
    USD: 'Dolar / TL Grafiği',
    EUR: 'Avro / TL Grafiği',
    ONS_TRY: 'Altın (gram) / TL Grafiği',
    EUR_USD: 'Avro / Dolar Grafiği',
    ONS: 'Ons / Dolar Grafiği',
  },
};

/** The language to show for the browser's `languages`: Turkish or English, whichever comes first. */
export function pickLanguage(languages) {
  const codes = languages.map((l) => l.toLowerCase().split('-')[0]);
  return codes.find((code) => code === 'tr' || code === 'en') ?? 'en';
}

export const stringsFor = (language) => (language === 'tr' ? tr : en);
