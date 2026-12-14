import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

class Buffer {
    private static final int BUFFER_LIMIT = 50;
    private final List<Integer> data = new ArrayList<>();
    private final Lock lock = new ReentrantLock();
    private final Condition conditionPut = lock.newCondition();
    private final Condition conditionRemove = lock.newCondition();
    
    public void put(int value) throws InterruptedException{
        lock.lock();
        try{
            while(data.size() >= BUFFER_LIMIT){
                conditionPut.await();
            }
            data.add(value);
            conditionRemove.signalAll();
        } finally{
            lock.unlock();
        }
        System.out.println("Inserted: " + value + " | Buffer size: " + data.size());
    }
    
    public int remove() throws InterruptedException{
        int value;
        lock.lock();
        try{
            while(data.isEmpty()){
                conditionRemove.await();
            }
            value = data.remove(0);
            conditionPut.signalAll();
        } finally{
            lock.unlock();
        }
        System.out.println("Removed: " + value + " | Buffer size: " + data.size());
        return value;
    }
}
