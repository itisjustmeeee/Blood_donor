package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface DashboardRepository extends JpaRepository<ru.mirea.blood.domain.DonationRequest, UUID> {
	@Query("select count(r) from DonationRequest r")
	long countAllRequests();
	@Query("select count(r) from DonationRequest r where r.archived=false")
	long countActive();
	@Query("select count(r) from DonationRequest r where r.archived=true")
	long countArchived();
	@Query("select coalesce(avg(r.bloodVolumeGoal),0) from DonationRequest r")
	double avgVolume();
}
