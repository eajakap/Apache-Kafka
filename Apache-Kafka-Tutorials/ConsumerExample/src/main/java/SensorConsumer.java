import java.util.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.*;
import java.sql.*;

public class SensorConsumer{
    private static final String DB_URL = "jdbc:mysql://localhost:3306/test?useSSL=false";

    public static void main(String[] args) throws Exception{

            String topicName = "SensorTopic";
            KafkaConsumer<String, String> consumer = null;
            int rCount;

            Properties props = new Properties();
            props.put("bootstrap.servers", "localhost:9092,localhost:9093");
            props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
            props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
            props.put("enable.auto.commit", "false");

            consumer = new KafkaConsumer<>(props);
            TopicPartition p0 = new TopicPartition(topicName, 0);
            TopicPartition p1 = new TopicPartition(topicName, 1);
            TopicPartition p2 = new TopicPartition(topicName, 2);

            try{
                consumer.assign(Arrays.asList(p0,p1,p2));
                System.out.println("Current position p0=" + consumer.position(p0)
                                 + " p1=" + consumer.position(p1)
                                 + " p2=" + consumer.position(p2));

                consumer.seek(p0, getOffsetFromDB(p0));
                consumer.seek(p1, getOffsetFromDB(p1));
                consumer.seek(p2, getOffsetFromDB(p2));
                System.out.println("New positions po=" + consumer.position(p0)
                                 + " p1=" + consumer.position(p1)
                                 + " p2=" + consumer.position(p2));

                System.out.println("Start Fetching Now");
                do{
                    ConsumerRecords<String, String> records = consumer.poll(1000);
                    System.out.println("Record polled " + records.count());
                    rCount = records.count();
                    for (ConsumerRecord<String, String> record : records){
                        saveAndCommit(record);
                    }
                }while (rCount>0);
            }finally{
                    consumer.close();
            }
    }

    private static long getOffsetFromDB(TopicPartition p) throws Exception {
        Class.forName("com.mysql.jdbc.Driver");
        String sql = "select `offset` from tss_offsets where topic_name=? and `partition`=?";
        try (Connection con = DriverManager.getConnection(DB_URL,"root","pandey");
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, p.topic());
            stmt.setInt(2, p.partition());
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next())
                    throw new SQLException("No stored offset for " + p);
                return rs.getLong("offset");
            }
        }
    }

    private static void saveAndCommit(ConsumerRecord<String, String> r) throws Exception {
        System.out.println("Topic=" + r.topic() + " Partition=" + r.partition() + " Offset=" + r.offset() + " Key=" + r.key() + " Value=" + r.value());
        Class.forName("com.mysql.jdbc.Driver");
        try (Connection con=DriverManager.getConnection(DB_URL,"root","pandey")){
            con.setAutoCommit(false);

            String insertSQL = "insert into tss_data values(?,?)";
            String updateSQL = "update tss_offsets set `offset`=? where topic_name=? and `partition`=?";
            try (PreparedStatement psInsert = con.prepareStatement(insertSQL);
                 PreparedStatement psUpdate = con.prepareStatement(updateSQL)) {
                psInsert.setString(1,r.key());
                psInsert.setString(2,r.value());
                psUpdate.setLong(1,r.offset()+1);
                psUpdate.setString(2,r.topic());
                psUpdate.setInt(3,r.partition());

                psInsert.executeUpdate();
                if (psUpdate.executeUpdate() != 1)
                    throw new SQLException("No stored offset for " + r.topic() + "-" + r.partition());
                con.commit();
            }
        }

    }
}