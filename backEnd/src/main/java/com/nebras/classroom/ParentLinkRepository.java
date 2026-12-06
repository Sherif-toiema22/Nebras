package com.nebras.classroom;

import com.nebras.user.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParentLinkRepository extends JpaRepository<ParentLink, ParentLinkId> {
    boolean existsByParentIdAndStudentId(Long parentId, Long studentId);
    List<ParentLink> findByStudentId(Long studentId);
    List<ParentLink> findByParentId(Long parentId);
    void deleteByParentId(Long parentId);

    /** عدد إخوة الطالب النشطين: طلاب آخرون يشتركون معه في ولي أمر واحد على الأقل. */
    @Query("select count(distinct l2.studentId) from ParentLink l1, ParentLink l2, User u2 "
         + "where l1.studentId = :studentId and l2.parentId = l1.parentId and l2.studentId <> :studentId "
         + "and u2.id = l2.studentId and u2.active = true")
    long countActiveSiblings(@Param("studentId") Long studentId);
    void deleteByStudentId(Long studentId);
}
