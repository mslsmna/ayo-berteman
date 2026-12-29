package id.temandiet

import org.json.JSONObject
import java.time.LocalDate

/** Simpanan HP yang tidak memakai kode program: profil yang diisi duluan, lalu program yang disusun dari berkas menu. */
class HpTanpaKode(private val simpanan: Simpanan) {
    private val o = try { JSONObject(simpanan.baca() ?: "{}") } catch (e: Exception) { JSONObject() }
    /** Profil yang diisi sebelum menunya ada. Sesudah itu yang berlaku profil di catatan. */
    val profil: Setelan? get() = o.optJSONObject("profil")?.let { try { Setelan.dari(it) } catch (e: Exception) { null } }
    val program: Program? get() = o.optJSONObject("program")?.let { try { Program(it) } catch (e: Exception) { null } }
    fun isiProfil(s: Setelan) { o.put("profil", s.json()); simpanan.tulis(o.toString()) }
    /** Memasang menu dari berkas. Menu yang lebih baru meneruskan hari dan jadwal belanja yang sudah jalan. */
    fun pasang(menu: JSONObject, kini: Setelan? = profil, t: LocalDate = hariIni()): Boolean { val s = kini ?: return false
        val x = try { BerkasMenu.pasang(menu, t, s.badan, s.target, jatah(s.badan, s.target), 0, program).also { Program(it) } } catch (e: Exception) { return false }
        o.put("program", x); simpanan.tulis(o.toString()); return true }
}
