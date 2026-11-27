package com.woodimension.app.data.content

import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import java.time.LocalDate

/** The data printed on a Woodimension certificate, as returned by a verifier. */
data class CertificateRecord(
    val code: String,
    val productName: String,
    val category: ProductCategory,
    val modelNumber: String,
    val woodType: WoodType,
    val manufacturingDate: LocalDate?,
    val personalisation: String,
)
