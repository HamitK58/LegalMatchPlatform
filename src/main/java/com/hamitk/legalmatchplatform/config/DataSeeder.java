package com.hamitk.legalmatchplatform.config;

import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import com.hamitk.legalmatchplatform.repository.ExpertiseAreaRepository;
import com.hamitk.legalmatchplatform.repository.TicketRepository;
import com.hamitk.legalmatchplatform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final ExpertiseAreaRepository expertiseAreaRepository;

    @Override
    public void run(String... args) {
        // Sistemdeki talep sayısı 10'dan azsa eksik senaryoları doldur
        if (ticketRepository.count() < 10) {
            System.out.println("🔄 Kurumsal test senaryoları (10 adet) veritabanına ekleniyor...");

            ExpertiseArea is = getOrCreateExpertise("İş Hukuku");
            ExpertiseArea tuketici = getOrCreateExpertise("Tüketici Hukuku");
            ExpertiseArea aile = getOrCreateExpertise("Aile Hukuku");
            ExpertiseArea ceza = getOrCreateExpertise("Ceza Hukuku");
            ExpertiseArea bilisim = getOrCreateExpertise("Bilişim Hukuku");
            ExpertiseArea miras = getOrCreateExpertise("Miras Hukuku");

            User client = userRepository.findByEmail("hamit@test.com").orElse(null);

            if (client != null) {
                List<Ticket> tickets = List.of(
                        buildTicket("Haksız İşten Çıkarma ve Kıdem", "5 yıldır çalıştığım fabrikadan küçülme bahanesiyle dün işten çıkarıldım. Haklarımı alamadım.", "Müvekkil, haksız fesih ile işten çıkarılmıştır. İhbar ve kıdem tazminatı için dava açılmalıdır.", is, client),
                        buildTicket("Ayıplı İkinci El Araç", "İki hafta önce aldığım aracın ağır hasar kayıtlı ve kilometresi düşürülmüş çıktı.", "Araçta gizli ayıp tespit edilmiştir. Tüketici Mahkemesinde bedel iadesi davası açılmalıdır.", tuketici, client),
                        buildTicket("Şiddetli Geçimsizlik ve Velayet", "Eşimle şiddetli geçimsizlik yaşıyoruz, 2 yaşındaki çocuğumun velayetini istiyorum.", "Çekişmeli boşanma, velayet ve iştirak nafakası taleplerini içeren süreç başlatılmalıdır.", aile, client),
                        buildTicket("Sosyal Medya Üzerinden Tehdit", "Eski iş ortağım Twitter üzerinden şahsıma ağır hakaretler edip ölümle tehdit ediyor.", "TCK kapsamında hakaret ve tehdit suçlarından savcılığa suç duyurusunda bulunulmalıdır.", ceza, client),
                        buildTicket("Kripto Para Hesabının Çalınması", "Borsadaki hesabıma yetkisiz erişim sağlanarak tüm varlıklarım başka cüzdana transfer edilmiş.", "Bilişim sistemlerine yetkisiz erişim ve hırsızlık suçundan siber suçlar birimine başvurulmalıdır.", bilisim, client),
                        buildTicket("İş Kazası Sonucu Maluliyet", "İnşaatta çalışırken iskeleden düştüm. Şirket güvenlik önlemi almamıştı, kalıcı hasarım var.", "İşverenin kusuru nedeniyle maddi/manevi tazminat ve maluliyet davası açılmalıdır.", is, client),
                        buildTicket("İnternet Alışverişi Dolandırıcılığı", "E-ticaret sitesinden aldığım 50.000 TL'lik bilgisayar gönderilmedi, site kapandı.", "Tüketici Hakem Heyeti/Mahkemesi ve nitelikli dolandırıcılık kapsamında savcılık süreci işletilmelidir.", tuketici, client),
                        buildTicket("Vasiyetnamenin İptali Talebi", "Vefat eden babam, akli dengesi yerinde değilken tüm mirasını bakıcısına bırakmış.", "Vasiyetnamenin iptali ve tenkis davası açılarak yasal miras paylarının iadesi talep edilmelidir.", miras, client),
                        buildTicket("Taksirle Trafik Kazası", "Işıklarda beklerken arkadan hızla gelen araç bana çarptı, hastanelik oldum.", "Taksirle yaralama suçundan ceza davası ve haksız fiil nedeniyle maddi/manevi tazminat süreci başlatılmalıdır.", ceza, client),
                        buildTicket("Kredi Kartı Kopyalanması", "Yurtdışı kaynaklı bir siteden kartımdan izinsiz 120.000 TL çekim yapılmış.", "Banka nezdinde ters ibraz (chargeback) süreci başlatılmalı ve bilişim suçu şikayeti yapılmalıdır.", bilisim, client)
                );

                ticketRepository.saveAll(tickets);
                System.out.println("✅ 10 profesyonel senaryo başarıyla eklendi!");
            }
        }
    }

    private ExpertiseArea getOrCreateExpertise(String name) {
        return expertiseAreaRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> expertiseAreaRepository.save(ExpertiseArea.builder().name(name).build()));
    }

    private Ticket buildTicket(String title, String desc, String summary, ExpertiseArea area, User client) {
        return Ticket.builder()
                .title(title).description(desc).aiSummary(summary)
                .status(TicketStatus.OPEN).expertiseArea(area).client(client)
                .build();
    }
}