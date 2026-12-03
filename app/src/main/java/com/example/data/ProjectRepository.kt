package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProjectRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("تم تبديل الحساب النشط")
        }
        return uid
    }

    fun observeProjects(userId: String): Flow<List<ProjectDocument>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProjectDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotes(userId: String, projectId: String): Flow<List<SiteNoteDocument>> = flow {
        require(userId.isNotBlank() && projectId.isNotBlank())
        val path = "users/$userId/projects/$projectId/notes"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("projects")
                .document(projectId)
                .collection("notes")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SiteNoteDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(userId: String, rawName: String, currency: String): Result<String> {
        val name = rawName.trim().take(120)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم المشروع"))
        var docPath = "users/$userId/projects"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path
            val dateLabel = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
            val safeCurrency = if (currency == "USD") "USD" else "IQD"
            val payload = mapOf(
                "userId" to uid,
                "name" to name,
                "dateLabel" to dateLabel,
                "netArea" to 0.0,
                "unitPrice" to 0.0,
                "totalCost" to 0.0,
                "currency" to safeCurrency,
                "deductionMode" to "full",
                "rooms" to emptyList<Map<String, Any>>(),
                "openings" to emptyList<Map<String, Any>>(),
                "materials" to emptyMap<String, Any>(),
                "sketchLines" to emptyList<Map<String, Any>>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank())
            val projRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = projRef.path
            // Delete child notes first to avoid orphaned subcollection records
            val notesSnap = projRef.collection("notes").get().await()
            for (noteDoc in notesSnap.documents) {
                noteDoc.reference.delete().await()
            }
            projRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveFullHouseMeasurements(
        userId: String,
        projectId: String,
        netArea: Double,
        unitPrice: Double,
        totalCost: Double,
        currency: String,
        deductionMode: DeductionMode,
        rooms: List<RoomMeasurement>,
        openings: List<OpeningDeduction>
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            val safeCurrency = if (currency == "USD") "USD" else "IQD"
            val updateMap = mapOf(
                "netArea" to netArea.coerceAtLeast(0.0),
                "unitPrice" to unitPrice.coerceAtLeast(0.0),
                "totalCost" to totalCost.coerceAtLeast(0.0),
                "currency" to safeCurrency,
                "deductionMode" to deductionMode.code,
                "rooms" to rooms.take(200).map { it.toFirestoreMap() },
                "openings" to openings.take(200).map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMaterialEstimate(
        userId: String,
        projectId: String,
        existingMaterials: Map<String, Map<String, Any?>>,
        estimate: MaterialEstimate
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            val merged = LinkedHashMap<String, Any>()
            existingMaterials.forEach { (k, v) ->
                merged[k] = v.filterValues { it != null }
            }
            merged[estimate.categoryKey] = estimate.toFirestoreMap()
            docRef.update(
                mapOf(
                    "materials" to merged,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSketchLines(
        userId: String,
        projectId: String,
        lines: List<SketchLine>
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "sketchLines" to lines.take(300).map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTextNote(
        userId: String,
        projectId: String,
        text: String
    ): Result<Unit> {
        val clean = text.trim().take(4000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("الملاحظة فارغة"))
        var docPath = "users/$userId/projects/$projectId/notes"
        return try {
            val uid = requireUserId(userId)
            val noteRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("notes").document()
            docPath = noteRef.path
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId,
                "type" to "text",
                "content" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
            noteRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addImageNote(
        userId: String,
        projectId: String,
        base64Jpeg: String,
        caption: String = ""
    ): Result<Unit> {
        if (base64Jpeg.isBlank() || base64Jpeg.length > 350000) {
            return Result.failure(IllegalArgumentException("حجم الصورة غير صالح"))
        }
        var docPath = "users/$userId/projects/$projectId/notes"
        return try {
            val uid = requireUserId(userId)
            val noteRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("notes").document()
            docPath = noteRef.path
            val cleanCaption = caption.trim().take(500)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("projectId", projectId)
                put("type", "image")
                put("content", base64Jpeg)
                if (cleanCaption.isNotEmpty()) put("caption", cleanCaption)
                put("createdAt", FieldValue.serverTimestamp())
            }
            noteRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, projectId: String, noteId: String): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId/notes/$noteId"
        return try {
            val uid = requireUserId(userId)
            val noteRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("notes").document(noteId)
            docPath = noteRef.path
            noteRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun exportAllToJson(userId: String, projects: List<ProjectDocument>): Result<String> {
        return try {
            val uid = requireUserId(userId)
            val arr = JSONArray()
            for (proj in projects) {
                val obj = JSONObject().apply {
                    put("name", proj.name)
                    put("dateLabel", proj.dateLabel)
                    put("netArea", proj.netArea)
                    put("unitPrice", proj.unitPrice)
                    put("totalCost", proj.totalCost)
                    put("currency", proj.currency)
                    put("deductionMode", proj.deductionMode)
                    put("rooms", JSONArray(proj.parsedRooms().map { r ->
                        JSONObject().apply {
                            put("type", r.type)
                            put("length", r.length)
                            put("width", r.width)
                            put("height", r.height)
                            put("count", r.count)
                            put("area", r.area)
                        }
                    }))
                    put("openings", JSONArray(proj.parsedOpenings().map { o ->
                        JSONObject().apply {
                            put("width", o.width)
                            put("height", o.height)
                            put("count", o.count)
                            put("area", o.area)
                        }
                    }))
                    val matObj = JSONObject()
                    proj.parsedMaterials().forEach { (k, v) ->
                        matObj.put(k, JSONObject().apply {
                            put("categoryKey", v.categoryKey)
                            put("title", v.title)
                            put("summary", v.summary)
                            put("primaryLabel", v.primaryLabel)
                            put("primaryValue", v.primaryValue)
                        })
                    }
                    put("materials", matObj)
                    put("sketchLines", JSONArray(proj.parsedSketchLines().map { s ->
                        JSONObject().apply {
                            put("x1", s.x1.toDouble())
                            put("y1", s.y1.toDouble())
                            put("x2", s.x2.toDouble())
                            put("y2", s.y2.toDouble())
                            put("lengthMeters", s.lengthMeters)
                        }
                    }))
                    val notesSnap = db.collection("users").document(uid)
                        .collection("projects").document(proj.id)
                        .collection("notes")
                        .orderBy("createdAt", Query.Direction.ASCENDING)
                        .get()
                        .await()
                    val notesArr = JSONArray()
                    notesSnap.toObjects(SiteNoteDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .forEach { n ->
                            notesArr.put(JSONObject().apply {
                                put("type", n.type)
                                put("content", n.content)
                                put("caption", n.caption)
                            })
                        }
                    put("notes", notesArr)
                }
                arr.put(obj)
            }
            Result.success(arr.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$userId/projects")
            Result.failure(e)
        }
    }

    suspend fun importFromJson(userId: String, jsonText: String): Result<Int> {
        return try {
            val uid = requireUserId(userId)
            val arr = JSONArray(jsonText)
            var imported = 0
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name").trim().take(120)
                if (name.isEmpty()) continue
                val fallbackDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
                val rawDate = obj.optString("dateLabel").ifBlank { obj.optString("date", fallbackDate) }
                val dateLabel = rawDate.take(40).ifBlank { fallbackDate }
                val currency = if (obj.optString("currency") == "USD") "USD" else "IQD"
                val deductionMode = DeductionMode.fromCode(obj.optString("deductionMode", "full")).code

                val legacyMeas = obj.optJSONObject("measurements")
                val legacyDetails = legacyMeas?.optJSONObject("details")

                val roomsList = mutableListOf<Map<String, Any>>()
                val roomsArr = obj.optJSONArray("rooms") ?: legacyDetails?.optJSONArray("rooms")
                if (roomsArr != null) {
                    for (j in 0 until minOf(roomsArr.length(), 200)) {
                        val r = roomsArr.getJSONObject(j)
                        roomsList.add(
                            RoomMeasurement(
                                type = r.optString("type", "غرفة"),
                                length = r.optDouble("length", r.optDouble("l", 0.0)).coerceAtLeast(0.0),
                                width = r.optDouble("width", r.optDouble("w", 0.0)).coerceAtLeast(0.0),
                                height = r.optDouble("height", r.optDouble("h", 0.0)).coerceAtLeast(0.0),
                                count = r.optInt("count", 1).coerceAtLeast(1),
                                area = r.optDouble("area", 0.0).coerceAtLeast(0.0)
                            ).toFirestoreMap()
                        )
                    }
                }

                val openingsList = mutableListOf<Map<String, Any>>()
                val opArr = obj.optJSONArray("openings") ?: legacyDetails?.optJSONArray("openings")
                if (opArr != null) {
                    for (j in 0 until minOf(opArr.length(), 200)) {
                        val o = opArr.getJSONObject(j)
                        openingsList.add(
                            OpeningDeduction(
                                width = o.optDouble("width", o.optDouble("w", 0.0)).coerceAtLeast(0.0),
                                height = o.optDouble("height", o.optDouble("h", 0.0)).coerceAtLeast(0.0),
                                count = o.optInt("count", 1).coerceAtLeast(1),
                                area = o.optDouble("area", 0.0).coerceAtLeast(0.0)
                            ).toFirestoreMap()
                        )
                    }
                }

                val materialsMap = LinkedHashMap<String, Any>()
                val matObj = obj.optJSONObject("materials")
                if (matObj != null) {
                    val keys = matObj.keys()
                    while (keys.hasNext() && materialsMap.size < 10) {
                        val k = keys.next()
                        val m = matObj.optJSONObject(k) ?: continue
                        val legacyType = m.optString("type", k)
                        val title = m.optString("title").ifBlank {
                            when (legacyType) {
                                "brick" -> "طابوق (${m.optInt("brickType", 24)} سم)"
                                "paint" -> "صبغ"
                                "conc", "concrete" -> "خرسانة صب"
                                "gypsum" -> "سقوف ثانوية"
                                "block" -> "بلوك بناء"
                                else -> "كاشي / سيراميك"
                            }
                        }
                        val summary = m.optString("summary").ifBlank {
                            when (legacyType) {
                                "brick" -> "${m.optInt("count")} طابوقة | أسمنت: ${m.optInt("cem")} كيس"
                                "paint" -> "${m.optInt("gal")} غالون"
                                "conc", "concrete" -> "${m.optString("vol")} m³ | أسمنت: ${m.optInt("cem")} كيس"
                                "gypsum" -> "${m.optInt("tiles")} بلاطة"
                                else -> "${m.optInt("count", m.optInt("pcs", 0))} قطعة"
                            }
                        }
                        materialsMap[k] = mapOf(
                            "categoryKey" to m.optString("categoryKey", k),
                            "title" to title,
                            "summary" to summary,
                            "primaryLabel" to m.optString("primaryLabel", title),
                            "primaryValue" to m.optString("primaryValue", summary)
                        )
                    }
                }

                val sketchList = mutableListOf<Map<String, Any>>()
                val skArr = obj.optJSONArray("sketchLines")
                if (skArr != null) {
                    for (j in 0 until minOf(skArr.length(), 300)) {
                        val s = skArr.getJSONObject(j)
                        sketchList.add(
                            SketchLine(
                                x1 = s.optDouble("x1", 0.0).toFloat(),
                                y1 = s.optDouble("y1", 0.0).toFloat(),
                                x2 = s.optDouble("x2", 0.0).toFloat(),
                                y2 = s.optDouble("y2", 0.0).toFloat(),
                                lengthMeters = s.optDouble("lengthMeters", s.optDouble("len", 0.0)).coerceAtLeast(0.0)
                            ).toFirestoreMap()
                        )
                    }
                }

                val legacyCosts = obj.optJSONObject("costs")
                val netArea = obj.optDouble("netArea", legacyMeas?.optDouble("net", 0.0) ?: 0.0).coerceAtLeast(0.0)
                val unitPrice = obj.optDouble(
                    "unitPrice",
                    legacyCosts?.optString("full_house_unit")?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                ).coerceAtLeast(0.0)
                val totalCost = obj.optDouble(
                    "totalCost",
                    legacyCosts?.optString("full_house_total")?.replace(",", "")?.toDoubleOrNull() ?: (netArea * unitPrice)
                ).coerceAtLeast(0.0)

                val docRef = db.collection("users").document(uid).collection("projects").document()
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "dateLabel" to dateLabel,
                        "netArea" to netArea,
                        "unitPrice" to unitPrice,
                        "totalCost" to totalCost,
                        "currency" to currency,
                        "deductionMode" to deductionMode,
                        "rooms" to roomsList,
                        "openings" to openingsList,
                        "materials" to materialsMap,
                        "sketchLines" to sketchList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val notesArr = obj.optJSONArray("notes") ?: obj.optJSONArray("chat")
                if (notesArr != null) {
                    for (j in 0 until notesArr.length()) {
                        val n = notesArr.getJSONObject(j)
                        val type = if (n.optString("type") == "image") "image" else "text"
                        val rawContent = n.optString("content")
                        if (rawContent.isBlank()) continue
                        val cleanContent = rawContent.removePrefix("data:image/jpeg;base64,")
                            .removePrefix("data:image/png;base64,")
                        if (type == "text") {
                            addTextNote(uid, docRef.id, cleanContent)
                        } else {
                            addImageNote(uid, docRef.id, cleanContent, n.optString("caption", ""))
                        }
                    }
                }
                imported++
            }
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/projects")
            Result.failure(e)
        }
    }
}
