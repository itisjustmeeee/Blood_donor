package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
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
	// Количество заявок по тегам
	@Query("""
    	SELECT t.name, COUNT(r)
    	FROM DonationRequest r
    	JOIN r.tags t
    	GROUP BY t.id, t.name
    	ORDER BY COUNT(r) DESC
	""")
	List<Object[]> countRequestsByTag();


	// Динамика создания заявок за период
	@Query(value = """
    	SELECT CAST(created_at AS date), COUNT(*)
    	FROM donation_request
    	WHERE created_at >= CAST(:fromDate AS date)
      	AND created_at < CAST(:toDate AS date) + INTERVAL '1 day'
    	GROUP BY CAST(created_at AS date)
    	ORDER BY CAST(created_at AS date)
    	""", nativeQuery = true)
	List<Object[]> countRequestsByCreatedDate(
    	@Param("fromDate") LocalDate fromDate,
    	@Param("toDate") LocalDate toDate
	);
	@Query("""
    	SELECT bg.code, bg.name, COUNT(r)
    	FROM DonationRequest r
    	JOIN r.donor d
    	JOIN d.bloodGroup bg
    	GROUP BY bg.id, bg.code, bg.name
    	ORDER BY bg.code
	""")
	List<Object[]> countRequestsByBloodGroup();
}
