import java.util.ArrayList;
import java.util.List;

class Buffer {
    private static final int BUFFER_LIMIT = 50;
    private final List<Integer> data = new ArrayList<>();

    public void put(int value) throws InterruptedException{
        synchronized(this){
            while(data.size() >= BUFFER_LIMIT){
                wait();
            }
            data.add(value);
            notifyAll();
        }
        System.out.println("Inserted: " + value + " | Buffer size: " + data.size());
    }
    
    public int remove() throws InterruptedException{
        int value;
        synchronized(this){
            while(data.isEmpty()){
                wait();
            }
            value = data.remove(0);
            notifyAll();

        }
        System.out.println("Removed: " + value + " | Buffer size: " + data.size());
        return value;
    }
}
