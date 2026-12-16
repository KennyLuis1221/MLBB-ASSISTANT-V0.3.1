import java.io.File
import com.mlbb.assistant.GameData13
fun load21(path:String)=File(path).inputStream().use{base->
 File(File(path).parentFile,"knowledge21.tsv").inputStream().use{GameData13.install21(base,it)}
}
