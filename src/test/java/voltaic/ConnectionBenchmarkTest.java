package voltaic;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;
import net.neoforged.neoforge.model.data.ModelData;
import voltaic.client.model.block.modelproperties.ModelPropertyConnections;
import voltaic.common.block.connect.EnumConnectType;
import org.junit.jupiter.api.Test;
class ConnectionBenchmarkTest {
 static volatile Object sink;
 @Test void measure() throws Exception {
  var bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
  bean.setThreadAllocatedMemoryEnabled(true);
  var old=new ModelData[729];var optimized=new ModelData[729];var values=EnumConnectType.values();
  for(int n=0;n<729;n++){int v=n;var arr=new EnumConnectType[6];for(int i=0;i<6;i++){arr[i]=values[v%3];v/=3;}Supplier<EnumConnectType[]> supplier=()->arr;old[n]=ModelData.builder().with(ModelPropertyConnections.INSTANCE,supplier).build();optimized[n]=ModelData.builder().with(ModelPropertyConnections.INSTANCE,new ModelPropertyConnections.Snapshot(arr)).build();}
  StringBuilder csv=new StringBuilder("sample,variant,ns_per_operation,bytes_per_operation\n");
  for(int sample=-8;sample<16;sample++)for(int order=0;order<2;order++){
   boolean packed=((sample+order)&1)==0;var inputs=packed?optimized:old;int iterations=1_000_000;
   long thread=Thread.currentThread().threadId(),allocated=bean.getThreadAllocatedBytes(thread),start=bean.getCurrentThreadCpuTime();
   for(int i=0;i<iterations;i++){var data=inputs[i%729];sink=packed?ModelPropertyConnections.snapshot(data):List.of(data.get(ModelPropertyConnections.INSTANCE).get());}
   long elapsed=bean.getCurrentThreadCpuTime()-start,bytes=bean.getThreadAllocatedBytes(thread)-allocated;
   if(sample>=0)csv.append(sample).append(',').append(packed?"immutable_snapshot":"upstream_list_key").append(',').append((double)elapsed/iterations).append(',').append((double)bytes/iterations).append('\n');
  }
  System.out.println("BENCHMARK_CSV_BEGIN\n"+csv+"BENCHMARK_CSV_END");
 }
}
