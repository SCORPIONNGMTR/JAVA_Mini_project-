package com.nie.bdms.service;

import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.BloodRequest;
import com.nie.bdms.model.DonationRecord;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.DonorStatus;
import com.nie.bdms.model.RequestStatus;
import com.nie.bdms.model.UrgencyLevel;
import com.nie.bdms.repository.FileDonationRecordRepository;
import com.nie.bdms.repository.FileDonorRepository;
import com.nie.bdms.repository.FileRequestRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Populates realistic initial Mysuru & Karnataka sample data if the repositories are empty.
 */
public class SeedDataService {
    private final FileDonorRepository donorRepo;
    private final FileRequestRepository requestRepo;
    private final FileDonationRecordRepository donationRepo;

    public SeedDataService(FileDonorRepository donorRepo,
                           FileRequestRepository requestRepo,
                           FileDonationRecordRepository donationRepo) {
        this.donorRepo = donorRepo;
        this.requestRepo = requestRepo;
        this.donationRepo = donationRepo;
    }

    public void seedIfEmpty() {
        if (donorRepo.count() > 0 || requestRepo.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();

        List<Donor> sampleDonors = List.of(
                new Donor("DNR-1001", "Jagadeesh J A", "8660238809", "2026ici_jagadeeshja_a@nie.ac.in",
                        "Mysuru", "Manandavadi Road", BloodGroup.O_POS, 21, DonorStatus.AVAILABLE,
                        LocalDate.now().minusDays(140), true, 3, now.minusDays(30), now),
                new Donor("DNR-1002", "Avinash G H", "9945960497", "2026ici_avinashgh_a@nie.ac.in",
                        "Mysuru", "Vijayanagar", BloodGroup.A_POS, 21, DonorStatus.AVAILABLE,
                        LocalDate.now().minusDays(180), true, 2, now.minusDays(28), now),
                new Donor("DNR-1003", "Nischith Gowda M", "9019234379", "2025ci_nischithgowdam_a@nie.ac.in",
                        "Mysuru", "Kuvempunagar", BloodGroup.B_POS, 20, DonorStatus.AVAILABLE,
                        null, true, 1, now.minusDays(25), now),
                new Donor("DNR-1004", "Abhishek B", "8618824144", "2025ci_abhishekb_a@nie.ac.in",
                        "Mysuru", "Gokulam", BloodGroup.O_NEG, 20, DonorStatus.AVAILABLE,
                        LocalDate.now().minusDays(120), true, 4, now.minusDays(20), now),
                new Donor("DNR-1005", "Likith Kothwal", "8660812350", "2025ci_likithkothwal_a@nie.ac.in",
                        "Mysuru", "Saraswathipuram", BloodGroup.AB_POS, 20, DonorStatus.AVAILABLE,
                        null, true, 1, now.minusDays(18), now),
                new Donor("DNR-1006", "Sneha Kulkarni", "9845011223", "sneha.k@example.com",
                        "Mysuru", "Jayalakshmipuram", BloodGroup.A_NEG, 24, DonorStatus.AVAILABLE,
                        LocalDate.now().minusDays(110), true, 2, now.minusDays(15), now),
                new Donor("DNR-1007", "Rohan Deshmukh", "9880123456", "rohan.d@example.com",
                        "Bengaluru", "Jayanagar", BloodGroup.B_NEG, 26, DonorStatus.AVAILABLE,
                        LocalDate.now().minusDays(200), true, 5, now.minusDays(12), now),
                new Donor("DNR-1008", "Kavya Rao", "9740112233", "kavya.rao@example.com",
                        "Mandya", "K R Pet", BloodGroup.AB_NEG, 23, DonorStatus.RECENTLY_DONATED,
                        LocalDate.now().minusDays(22), true, 2, now.minusDays(22), now),
                new Donor("DNR-1009", "Pranav Shetty", "9900112244", "pranav.s@example.com",
                        "Bengaluru", "Indiranagar", BloodGroup.O_POS, 28, DonorStatus.UNAVAILABLE,
                        LocalDate.now().minusDays(150), false, 1, now.minusDays(10), now)
        );
        sampleDonors.forEach(donorRepo::save);

        BloodRequest req1 = new BloodRequest(
                "REQ-1001", "BDMS-1001", "Ramesh Nayak", BloodGroup.O_NEG, 2,
                "JSS Hospital", "Mysuru", "MG Road", "9845123450", "Suresh Nayak",
                UrgencyLevel.CRITICAL, RequestStatus.PENDING, null, null,
                "Emergency trauma surgery; immediate O- units required.",
                now.minusHours(3), now.minusHours(3),
                List.of(now.minusHours(3).withNano(0) + " :: Request submitted online (CRITICAL) for 2 unit(s) of O- at JSS Hospital")
        );
        BloodRequest req2 = new BloodRequest(
                "REQ-1002", "BDMS-1002", "Meenakshi Devi", BloodGroup.A_POS, 1,
                "Apollo BGS Hospital", "Mysuru", "Kuvempunagar", "9845987654", "Karthik Rao",
                UrgencyLevel.HIGH, RequestStatus.MATCHED, "DNR-1002", "Avinash G H (A+)",
                "Scheduled cardiac procedure tomorrow morning.",
                now.minusDays(1), now.minusHours(6),
                List.of(
                        now.minusDays(1).withNano(0) + " :: Request submitted online (HIGH) for 1 unit(s) of A+ at Apollo BGS Hospital",
                        now.minusHours(6).withNano(0) + " :: Matched with donor Avinash G H [DNR-1002]"
                )
        );
        BloodRequest req3 = new BloodRequest(
                "REQ-1003", "BDMS-1003", "Harish Kumar", BloodGroup.AB_NEG, 1,
                "K R Hospital", "Mysuru", "Irwin Road", "9731001122", "Deepa Harish",
                UrgencyLevel.NORMAL, RequestStatus.FULFILLED, "DNR-1008", "Kavya Rao (AB-)",
                "Completed successfully with verified donor.",
                now.minusDays(22), now.minusDays(22),
                List.of(
                        now.minusDays(22).withNano(0) + " :: Request submitted online (NORMAL) for 1 unit(s) of AB- at K R Hospital",
                        now.minusDays(22).withNano(0) + " :: Matched with donor Kavya Rao [DNR-1008]",
                        now.minusDays(22).withNano(0) + " :: Status updated to Fulfilled"
                )
        );
        requestRepo.save(req1);
        requestRepo.save(req2);
        requestRepo.save(req3);

        donationRepo.save(new DonationRecord(
                "DON-1001", "DNR-1008", "Kavya Rao", "REQ-1003", "BDMS-1003",
                BloodGroup.AB_NEG, 1, "K R Hospital", "Mysuru", LocalDate.now().minusDays(22)
        ));
    }
}
