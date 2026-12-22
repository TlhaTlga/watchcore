


//analiz yapan yapay zeka motorunun hesaplama sonuçlarını MonitorFingerPrint entitysine veya
// servis katmanına aktarkamk için kullandığı veri taşıyıcı modeldir.
package com.watchcore.fingerprint.model;

import java.util.List;
import java.util.Map;


// record kullanılmasının sebebi build anotasyonunu kullanmadan  metodları otomatik olarak doldurmaktır.
//record aynı zamanda getter ve build anotasyonunun birlikte sağladığı değiştirlmezlik ilkesini tek başına sağlar.
//sınıfın yalnızca veri taşıdığı herhangi bir iş mantığı gütmediği belirtilir.
public record FingerprintAnalysis(
        //record yapısında get ön ekine ihtiyaç yoktur.
        boolean baselineReady,//anomali hesabı için referans alınacak veri seti tamamlandı mı?
        int baselineSampleSize,
        double anomalyScore,//
        boolean anomalous,//sistem anomali olarak işaretlendi mi?
        Map<String, Double> baselineMedians,//özniteliklerin referans medyan değerleri
        Map<String, Double> deviationScores,//öznitelik bazlı standart sapma skorları
        List<String> reasons//anomali nedenlerinin listesi
) {
}
