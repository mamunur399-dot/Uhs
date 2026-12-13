package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Shared school Firestore repository managing the top-level `students` collection (`/students`)
 * and zero-trust parent lookup projections (`parent_portals` and `portal_index`).
 */
class StudentsRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Google দিয়ে লগইন করা প্রয়োজন।")

  private fun studentsCollection() = db.collection(COLLECTION_STUDENTS)

  private fun studentContactsCollection() = db.collection(COLLECTION_STUDENT_CONTACTS)

  fun observeStudents(): Flow<List<Student>> = flow {
    val uid = requireUserId()
    val path = COLLECTION_STUDENTS
    emitAll(
      studentsCollection()
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Student::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeStudentContacts(isAdmin: Boolean): Flow<List<StudentContact>> {
    if (!isAdmin) return flowOf(emptyList())
    return flow {
      val uid = requireUserId()
      val path = COLLECTION_STUDENT_CONTACTS
      emitAll(
        studentContactsCollection()
          .snapshots()
          .map { snapshot ->
            snapshot.toObjects(
              StudentContact::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              emit(emptyList())
              return@catch
            }
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
          }
      )
    }
  }

  suspend fun addStudent(
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String = SchoolFormatters.todayIsoDate(),
    guardian: String = "",
    phone: String = "",
    relation: String = "পিতা",
    father: String = "",
    photoBase64: String = "",
    photoUrl: String = "",
    existingStudents: List<Student> = emptyList(),
  ): Result<String> {
    var docPath = COLLECTION_STUDENTS
    return try {
      val uid = requireUserId()
      val validated =
        validateStudentFields(
          schoolClass = schoolClass,
          roll = roll,
          name = name,
          admissionDate = admissionDate,
          guardian = guardian,
          phone = phone,
          relation = relation,
          father = father,
          photoBase64 = photoBase64,
          photoUrl = photoUrl,
        )

      val docRef = studentsCollection().document()
      docPath = docRef.path
      val contactRef = studentContactsCollection().document(docRef.id)
      val batch = db.batch()
      batch.set(
        docRef,
        mapOf(
          "userId" to uid,
          "schoolClass" to validated.schoolClass,
          "roll" to validated.roll,
          "name" to validated.name,
          "admissionDate" to validated.admissionDate,
          "guardian" to validated.guardian,
          "phone" to "",
          "relation" to validated.relation,
          "father" to validated.father,
          "photoBase64" to validated.photoBase64,
          "photoUrl" to validated.photoUrl,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        contactRef,
        mapOf(
          "userId" to uid,
          "studentId" to docRef.id,
          "phone" to validated.phone,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      val createdStudent =
        Student(
          id = docRef.id,
          userId = uid,
          schoolClass = validated.schoolClass,
          roll = validated.roll,
          name = validated.name,
          admissionDate = validated.admissionDate,
          guardian = validated.guardian,
          phone = validated.phone,
          relation = validated.relation,
          father = validated.father,
          photoBase64 = validated.photoBase64,
          photoUrl = validated.photoUrl,
        )
      syncPortalForStudents(
        changedStudents = listOf(createdStudent),
        allStudents = existingStudents + createdStudent,
      )

      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateStudent(
    studentId: String,
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String,
    guardian: String = "",
    phone: String = "",
    relation: String = "পিতা",
    father: String = "",
    photoBase64: String = "",
    photoUrl: String = "",
    existingStudents: List<Student> = emptyList(),
  ): Result<Unit> {
    var docPath = "$COLLECTION_STUDENTS/$studentId"
    return try {
      requireUserId()
      require(studentId.isNotBlank()) { "Student ID cannot be blank for update." }
      val validated =
        validateStudentFields(
          schoolClass = schoolClass,
          roll = roll,
          name = name,
          admissionDate = admissionDate,
          guardian = guardian,
          phone = phone,
          relation = relation,
          father = father,
          photoBase64 = photoBase64,
          photoUrl = photoUrl,
        )

      val docRef = studentsCollection().document(studentId)
      docPath = docRef.path
      val contactRef = studentContactsCollection().document(studentId)
      val batch = db.batch()
      batch.update(
        docRef,
        mapOf(
          "schoolClass" to validated.schoolClass,
          "roll" to validated.roll,
          "name" to validated.name,
          "admissionDate" to validated.admissionDate,
          "guardian" to validated.guardian,
          "phone" to "",
          "relation" to validated.relation,
          "father" to validated.father,
          "photoBase64" to validated.photoBase64,
          "photoUrl" to validated.photoUrl,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        contactRef,
        mapOf(
          "userId" to requireUserId(),
          "studentId" to studentId,
          "phone" to validated.phone,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      val updatedStudent =
        Student(
          id = studentId,
          schoolClass = validated.schoolClass,
          roll = validated.roll,
          name = validated.name,
          admissionDate = validated.admissionDate,
          guardian = validated.guardian,
          phone = validated.phone,
          relation = validated.relation,
          father = validated.father,
          photoBase64 = validated.photoBase64,
          photoUrl = validated.photoUrl,
        )
      val mergedList =
        existingStudents.map { if (it.id == studentId) updatedStudent else it }.let { list ->
          if (list.any { it.id == studentId }) list else list + updatedStudent
        }
      syncPortalForStudents(changedStudents = listOf(updatedStudent), allStudents = mergedList)

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun batchUpdateStudentClasses(
    updates: Map<String, String>,
    allStudents: List<Student>,
  ): Result<Int> =
    batchUpdateStudentsClassAndRoll(
      classUpdates = updates,
      rollUpdates = emptyMap(),
      allStudents = allStudents,
    )

  suspend fun batchUpdateStudentsClassAndRoll(
    classUpdates: Map<String, String>,
    rollUpdates: Map<String, String>,
    allStudents: List<Student>,
  ): Result<Int> {
    if (classUpdates.isEmpty() && rollUpdates.isEmpty()) return Result.success(0)
    return try {
      requireUserId()
      val validClassUpdates =
        classUpdates.filter { (id, targetClass) ->
          id.isNotBlank() && targetClass in SCHOOL_CLASSES
        }
      val validRollUpdates =
        rollUpdates
          .mapValues { (_, roll) -> SchoolFormatters.normalizeRoll(roll).take(20) }
          .filter { (id, roll) -> id.isNotBlank() && roll.isNotBlank() }

      val targetIds = (validClassUpdates.keys + validRollUpdates.keys).distinct()
      if (targetIds.isEmpty()) return Result.success(0)

      targetIds.chunked(380).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { studentId ->
          val fields = linkedMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
          validClassUpdates[studentId]?.let { fields["schoolClass"] = it }
          validRollUpdates[studentId]?.let { fields["roll"] = it }
          batch.update(studentsCollection().document(studentId), fields)
        }
        batch.commit().await()
      }

      val updatedAllStudents =
        allStudents.map { st ->
          val nextClass = validClassUpdates[st.id]
          val nextRoll = validRollUpdates[st.id]
          if (nextClass != null || nextRoll != null) {
            st.copy(
              schoolClass = nextClass ?: st.schoolClass,
              roll = nextRoll ?: st.roll,
            )
          } else {
            st
          }
        }
      val targetIdSet = targetIds.toSet()
      val changedStudents = updatedAllStudents.filter { it.id in targetIdSet }
      if (changedStudents.isNotEmpty()) {
        syncPortalForStudents(changedStudents = changedStudents, allStudents = updatedAllStudents)
      }
      Result.success(changedStudents.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, COLLECTION_STUDENTS)
      Result.failure(e)
    }
  }

  suspend fun importRosterStudents(
    entries: List<RosterSeedEntry>,
    existingStudents: List<Student>,
    forcePortalSync: Boolean = false,
  ): Result<Int> {
    val collectionPath = COLLECTION_STUDENTS
    return try {
      val uid = requireUserId()

      // First migrate any legacy students from /users/{uid}/students if shared collection is empty
      val migratedStudents =
        if (existingStudents.isEmpty()) {
          migrateLegacyStudentsFromUserScope(uid)
        } else {
          emptyList()
        }

      val combinedExisting = existingStudents + migratedStudents
      val existingIds = combinedExisting.mapTo(HashSet()) { it.id }
      val existingClassRolls =
        combinedExisting.mapTo(HashSet()) { "${it.schoolClass}::${it.roll.trim()}" }

      val toCreate =
        entries.filter { entry ->
          entry.id.isNotBlank() &&
            entry.id !in existingIds &&
            "${entry.schoolClass}::${entry.roll.trim()}" !in existingClassRolls
        }

      val createdStudents = mutableListOf<Student>()
      if (toCreate.isNotEmpty()) {
        toCreate.chunked(380).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { entry ->
            val validated =
              validateStudentFields(
                schoolClass = entry.schoolClass,
                roll = entry.roll,
                name = entry.name,
                admissionDate = entry.admissionDate,
                guardian = entry.father,
                phone = entry.phone,
                relation = "পিতা",
                father = entry.father,
              )
            val docRef = studentsCollection().document(entry.id)
            val contactRef = studentContactsCollection().document(entry.id)
            val payload =
              mapOf(
                "userId" to uid,
                "schoolClass" to validated.schoolClass,
                "roll" to validated.roll,
                "name" to validated.name,
                "admissionDate" to validated.admissionDate,
                "guardian" to validated.guardian,
                "phone" to "",
                "relation" to validated.relation,
                "father" to validated.father,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            batch.set(docRef, payload)
            batch.set(
              contactRef,
              mapOf(
                "userId" to uid,
                "studentId" to entry.id,
                "phone" to validated.phone,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            createdStudents.add(
              Student(
                id = entry.id,
                userId = uid,
                schoolClass = validated.schoolClass,
                roll = validated.roll,
                name = validated.name,
                admissionDate = validated.admissionDate,
                guardian = validated.guardian,
                phone = validated.phone,
                relation = validated.relation,
                father = validated.father,
              )
            )
          }
          batch.commit().await()
        }
      }

      val allStudentsAfterImport = combinedExisting + createdStudents
      val toSyncPortal =
        if (forcePortalSync || createdStudents.isNotEmpty() || migratedStudents.isNotEmpty()) {
          allStudentsAfterImport
        } else {
          emptyList()
        }
      if (toSyncPortal.isNotEmpty()) {
        syncPortalForStudents(changedStudents = toSyncPortal, allStudents = allStudentsAfterImport)
      }

      Result.success(createdStudents.size + migratedStudents.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, collectionPath)
      Result.failure(e)
    }
  }

  suspend fun syncPortalForStudents(
    changedStudents: List<Student>,
    allStudents: List<Student>,
  ) = coroutineScope {
    if (changedStudents.isEmpty()) return@coroutineScope

    val indexMap = linkedMapOf<String, MutableSet<String>>()
    val impactedHashes = hashSetOf<String>()

    changedStudents.forEach { st ->
      SchoolFormatters.phoneLookupHash(st.phone)?.let { impactedHashes.add(it) }
      SchoolFormatters.classRollLookupHash(st.schoolClass, st.roll)?.let { impactedHashes.add(it) }
      SchoolFormatters.classNameLookupHash(st.schoolClass, st.name)?.let { impactedHashes.add(it) }
      impactedHashes.addAll(
        SchoolFormatters.nameTokenHashesForStudent(st.schoolClass, st.name, st.father, st.guardian)
      )
    }

    allStudents.forEach { st ->
      val hashes =
        buildList {
          SchoolFormatters.phoneLookupHash(st.phone)?.let { add(it) }
          SchoolFormatters.classRollLookupHash(st.schoolClass, st.roll)?.let { add(it) }
          SchoolFormatters.classNameLookupHash(st.schoolClass, st.name)?.let { add(it) }
          addAll(
            SchoolFormatters.nameTokenHashesForStudent(
              st.schoolClass,
              st.name,
              st.father,
              st.guardian,
            )
          )
        }.distinct()
      hashes.forEach { h ->
        if (h in impactedHashes) {
          indexMap.getOrPut(h) { linkedSetOf() }.add(st.id)
        }
      }
    }

    val existingPortalIds = hashSetOf<String>()
    changedStudents.chunked(25).forEach { chunk ->
      val existingInChunk =
        chunk.map { st ->
          async {
            val exists =
              runCatching {
                db.collection(COLLECTION_PARENT_PORTALS).document(st.id).get().await().exists()
              }.getOrDefault(false)
            if (exists) st.id else null
          }
        }.awaitAll().filterNotNull()
      existingPortalIds.addAll(existingInChunk)
    }

    val safeWriteOps = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
    changedStudents.forEach { st ->
      val portalRef = db.collection(COLLECTION_PARENT_PORTALS).document(st.id)
      if (st.id in existingPortalIds) {
        safeWriteOps.add { batch ->
          batch.update(
            portalRef,
            mapOf(
              "schoolClass" to st.schoolClass,
              "roll" to st.roll.trim().take(20),
              "name" to st.name.trim().take(120),
              "guardian" to st.guardian.trim().take(120),
              "father" to st.father.trim().take(120),
              "maskedPhone" to "",
              "photoBase64" to st.photoBase64.trim().take(60_000),
              "photoUrl" to sanitizePhotoUrl(st.photoUrl),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      } else {
        safeWriteOps.add { batch ->
          batch.set(
            portalRef,
            mapOf(
              "studentId" to st.id,
              "schoolClass" to st.schoolClass,
              "roll" to st.roll.trim().take(20),
              "name" to st.name.trim().take(120),
              "guardian" to st.guardian.trim().take(120),
              "father" to st.father.trim().take(120),
              "maskedPhone" to "",
              "publishedResults" to emptyMap<String, Any>(),
              "photoBase64" to st.photoBase64.trim().take(60_000),
              "photoUrl" to sanitizePhotoUrl(st.photoUrl),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
    }

    indexMap.forEach { (hash, ids) ->
      val indexRef = db.collection(COLLECTION_PORTAL_INDEX).document(hash)
      safeWriteOps.add { batch ->
        batch.set(
          indexRef,
          mapOf(
            "studentIds" to ids.take(30),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
    }

    safeWriteOps.chunked(380).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { op -> op(batch) }
      batch.commit().await()
    }
  }

  private suspend fun migrateLegacyStudentsFromUserScope(uid: String): List<Student> {
    return try {
      val legacySnap =
        db.collection("users").document(uid).collection(COLLECTION_STUDENTS).get().await()
      if (legacySnap.isEmpty) return emptyList()
      val legacyList =
        legacySnap.toObjects(
          Student::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      val migrated = mutableListOf<Student>()
      legacyList.chunked(380).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { st ->
          val validated =
            validateStudentFields(
              schoolClass = st.schoolClass,
              roll = st.roll,
              name = st.name,
              admissionDate = st.admissionDate,
              guardian = st.guardian,
              phone = st.phone,
              relation = st.relation,
              father = st.father,
            )
          val docRef = studentsCollection().document(st.id)
          batch.set(
            docRef,
            mapOf(
              "userId" to uid,
              "schoolClass" to validated.schoolClass,
              "roll" to validated.roll,
              "name" to validated.name,
              "admissionDate" to validated.admissionDate,
              "guardian" to validated.guardian,
              "phone" to "",
              "relation" to validated.relation,
              "father" to validated.father,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          batch.set(
            studentContactsCollection().document(st.id),
            mapOf(
              "userId" to uid,
              "studentId" to st.id,
              "phone" to validated.phone,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          migrated.add(st.copy(userId = uid))
        }
        batch.commit().await()
      }
      migrated
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun migrateLegacyPhonesToContacts(studentsWithLegacyPhones: List<Student>) {
    if (studentsWithLegacyPhones.isEmpty()) return
    try {
      val uid = requireUserId()
      studentsWithLegacyPhones.chunked(180).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { st ->
          val cleanPhone = st.phone.trim().take(30)
          batch.set(
            studentContactsCollection().document(st.id),
            mapOf(
              "userId" to uid,
              "studentId" to st.id,
              "phone" to cleanPhone,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          batch.update(
            studentsCollection().document(st.id),
            mapOf(
              "phone" to "",
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        batch.commit().await()
      }
    } catch (_: Exception) {
      // Best-effort migration for Admin session
    }
  }

  suspend fun deleteStudent(studentId: String): Result<Unit> {
    var docPath = "$COLLECTION_STUDENTS/$studentId"
    return try {
      requireUserId()
      require(studentId.isNotBlank()) { "Student ID cannot be blank." }
      val docRef = studentsCollection().document(studentId)
      docPath = docRef.path
      docRef.delete().await()
      runCatching { studentContactsCollection().document(studentId).delete().await() }
      runCatching { db.collection(COLLECTION_PARENT_PORTALS).document(studentId).delete().await() }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private data class ValidatedStudentFields(
    val schoolClass: String,
    val roll: String,
    val name: String,
    val admissionDate: String,
    val guardian: String,
    val phone: String,
    val relation: String,
    val father: String,
    val photoBase64: String,
    val photoUrl: String,
  )

  private fun sanitizePhotoUrl(raw: String): String =
    com.example.security.SchoolWebsiteSecurity.sanitizeSafePublicHttpsUrl(raw).take(500)

  private fun validateStudentFields(
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String,
    guardian: String,
    phone: String,
    relation: String,
    father: String,
    photoBase64: String = "",
    photoUrl: String = "",
  ): ValidatedStudentFields {
    val cleanClass = schoolClass.trim()
    val cleanRoll = roll.trim()
    val cleanName = name.trim()
    val cleanAdmissionDate = admissionDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }
    val cleanGuardian = guardian.trim()
    val cleanPhone = phone.trim()
    val cleanRelation = if (relation in GUARDIAN_RELATIONS) relation else "পিতা"
    val cleanFather = father.trim()
    val cleanPhotoBase64 = photoBase64.trim().take(60_000)
    val cleanPhotoUrl = sanitizePhotoUrl(photoUrl)

    require(cleanClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
    require(cleanRoll.isNotEmpty() && cleanRoll.length <= 20) { "সঠিক রোল নম্বর লিখুন।" }
    require(cleanName.isNotEmpty() && cleanName.length <= 120) { "শিক্ষার্থীর নাম লিখুন।" }
    require(cleanAdmissionDate.length <= 20) { "ভর্তির তারিখ সর্বোচ্চ ২০ অক্ষরের হতে হবে।" }
    require(cleanGuardian.length <= 120) { "অভিভাবকের নাম সর্বোচ্চ ১২০ অক্ষরের হতে হবে।" }
    require(cleanPhone.length <= 30) { "মোবাইল নম্বর সর্বোচ্চ ৩০ অক্ষরের হতে হবে।" }
    require(cleanFather.length <= 120) { "পিতার নাম সর্বোচ্চ ১২০ অক্ষরের হতে হবে।" }

    return ValidatedStudentFields(
      schoolClass = cleanClass,
      roll = cleanRoll,
      name = cleanName,
      admissionDate = cleanAdmissionDate,
      guardian = cleanGuardian,
      phone = cleanPhone,
      relation = cleanRelation,
      father = cleanFather,
      photoBase64 = cleanPhotoBase64,
      photoUrl = cleanPhotoUrl,
    )
  }

  companion object {
    const val COLLECTION_STUDENTS = "students"
    const val COLLECTION_STUDENT_CONTACTS = "student_contacts"
    const val COLLECTION_PARENT_PORTALS = "parent_portals"
    const val COLLECTION_PORTAL_INDEX = "portal_index"
  }
}
