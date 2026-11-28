package com.cristo.scanf.features.admin.data.mapper

import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.admin.data.remote.AdminMessageDto
import com.cristo.scanf.features.admin.data.remote.AdminReportDto
import com.cristo.scanf.features.admin.data.remote.AdminStatsDto
import com.cristo.scanf.features.admin.data.remote.AdminUserDto
import com.cristo.scanf.features.admin.data.remote.ProductRequestDto
import com.cristo.scanf.features.admin.domain.model.AdminMessage
import com.cristo.scanf.features.admin.domain.model.AdminReport
import com.cristo.scanf.features.admin.domain.model.AdminStats
import com.cristo.scanf.features.admin.domain.model.AdminUser
import com.cristo.scanf.features.admin.domain.model.MessageStatus
import com.cristo.scanf.features.admin.domain.model.NutritionChanges
import com.cristo.scanf.features.admin.domain.model.ProductDraft
import com.cristo.scanf.features.admin.domain.model.TopProduct
import com.cristo.scanf.features.product.data.remote.dto.NutritionDto
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import com.cristo.scanf.features.reports.domain.model.ReportType
import java.time.Instant

private fun String.toMillis(): Long = runCatching { Instant.parse(this).toEpochMilli() }.getOrDefault(0L)

fun AdminStatsDto.toDomain() = AdminStats(
    totalUsers = totalUsers,
    totalScans = totalScans,
    totalProducts = totalProducts,
    pendingReports = pendingReports,
    newMessages = newMessages,
    topProducts = topProducts.map { TopProduct(it.productId, it.name, it.scans) },
)

fun AdminUserDto.toDomain() = AdminUser(
    id = id,
    name = name,
    email = email,
    role = UserRole.fromValue(role),
    isActive = isActive,
)

fun AdminReportDto.toDomain() = AdminReport(
    id = id,
    type = ReportType.fromValue(type),
    description = description,
    status = ReportStatus.fromValue(status),
    adminResponse = adminResponse,
    createdAt = createdAt.toMillis(),
    productName = product?.name.orEmpty(),
    barcode = product?.barcode,
    userName = user?.name.orEmpty(),
    userEmail = user?.email.orEmpty(),
)

fun AdminMessageDto.toDomain() = AdminMessage(
    id = id,
    name = name,
    email = email,
    subject = subject,
    message = message,
    status = MessageStatus.fromValue(status),
    adminResponse = adminResponse,
    createdAt = createdAt.toMillis(),
)

fun NutritionChanges.toDto() = NutritionDto(
    calories100g = calories,
    fat100g = fat,
    sugars100g = sugars,
    salt100g = salt,
    proteins100g = proteins,
)

fun ProductDraft.toRequest() = ProductRequestDto(
    barcode = barcode,
    name = name,
    brand = brand,
    quantity = quantity,
    imageUrl = imageUrl,
    nutriscore = nutriScore,
    novaGroup = novaGroup,
    nutrition = NutritionDto(
        calories100g = calories,
        fat100g = fat,
        sugars100g = sugars,
        salt100g = salt,
        proteins100g = proteins,
    ),
    ingredients = ingredients,
)
