package uk.gov.justice.digital.hmpps.entity

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import org.hibernate.type.YesNoConverter
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.exception.NotFoundException
import uk.gov.justice.digital.hmpps.model.CodeDescription
import uk.gov.justice.digital.hmpps.utils.Extensions.reportMissing

@Entity
@Immutable
@Table(name = "r_standard_reference_list")
class ReferenceData(
    @Id
    @Column(name = "standard_reference_list_id")
    val id: Long,

    @Column(name = "code_value")
    val code: String,

    @Column(name = "code_description")
    val description: String,

    @Column(name = "reference_data_master_id", nullable = false)
    val datasetId: Long,

    @Convert(converter = YesNoConverter::class)
    val selectable: Boolean
)

fun ReferenceData.toCodeDescription() = CodeDescription(
    code = this.code,
    description = this.description
)

@Immutable
@Entity
@Table(name = "r_reference_data_master")
class Dataset(
    @Id
    @Column(name = "reference_data_master_id")
    val id: Long,

    @Column(name = "code_set_name")
    val code: String
) {
    companion object {
        const val UPW_PROJECT_TYPE = "UPW PROJECT TYPE"
        const val UPW_WORK_QUALITY = "UPW WORK QUALITY"
        const val UPW_BEHAVIOUR = "UPW BEHAVIOUR"
        const val NON_WORKING_DAYS = "NON WORKING DAYS"
        const val UPW_FREQUENCY = "UPW PROJECT FREQUENCY"
        const val UPW_PROJECT_CATEGORY = "UPW PROJECT CATEGORY"
        const val UPW_STATUS = "UPW STATUS"
        const val UPW_ADJUSTMENT_REASON = "ORDER LENGTH ADJUSTMENT REASON"
    }
}

interface ReferenceDataRepository : JpaRepository<ReferenceData, Long> {
    @Query(
        """
        select rd from ReferenceData rd
        join Dataset ds on rd.datasetId = ds.id
        where ds.code = :datasetCode and rd.code = :code
    """
    )
    fun findByCodeAndDatasetCode(code: String, datasetCode: String): ReferenceData?

    @Query(
        """
        select rd from ReferenceData rd
        join Dataset ds on rd.datasetId = ds.id
        where ds.code = :datasetCode and rd.selectable = true
    """
    )
    fun findByDatasetCode(datasetCode: String): List<ReferenceData>

    @Query(
        """
        select rd from ReferenceData rd
        join Dataset ds on rd.datasetId = ds.id
        where ds.code = :datasetCode and rd.code in (:codes) and rd.selectable = true
    """
    )
    fun findSelectableByDatasetCodeAndCodeIn(datasetCode: String, codes: Collection<String>): List<ReferenceData>

    @Query(
        """
    select rd from ReferenceData rd
    join Dataset ds on rd.datasetId = ds.id
    where ds.code = :datasetCode and rd.code in (:codes)
"""
    )
    fun findByDatasetCodeAndCodeIn(datasetCode: String, codes: Collection<String>): List<ReferenceData>
}

fun ReferenceDataRepository.getProjectTypesByCodeIn(codes: Collection<String>): Map<String, ReferenceData> {
    return findSelectableByDatasetCodeAndCodeIn(Dataset.UPW_PROJECT_TYPE, codes.toSet())
        .associateBy { it.code }
        .reportMissing("Project Type Code(s)", codes.toSet())
}

fun ReferenceDataRepository.getWorkQuality(code: String): ReferenceData =
    findByCodeAndDatasetCode(code, Dataset.UPW_WORK_QUALITY)
        ?: throw NotFoundException(Dataset.UPW_WORK_QUALITY, "code", code)

fun ReferenceDataRepository.getBehaviour(code: String): ReferenceData =
    findByCodeAndDatasetCode(code, Dataset.UPW_BEHAVIOUR)
        ?: throw NotFoundException(Dataset.UPW_BEHAVIOUR, "code", code)

fun ReferenceDataRepository.getStatus(code: String): ReferenceData =
    findByCodeAndDatasetCode(code, Dataset.UPW_STATUS)
        ?: throw NotFoundException(Dataset.UPW_STATUS, "code", code)

fun ReferenceDataRepository.getAdjustmentReason(code: String): ReferenceData =
    findByCodeAndDatasetCode(code, Dataset.UPW_ADJUSTMENT_REASON)
        ?: throw NotFoundException(Dataset.UPW_ADJUSTMENT_REASON, "code", code)