package SystemAlgorithms;
//certain capacity cache on which we can perform get and put
//whern the capacity is reached during a aPUT we deleted th least recebtly used key
//doubly Linked list for O(1) insertion and deltion time and track of recency 
// map with key--> node* for O(1) look up of a key node adress.

import java.util.HashMap;

import org.w3c.dom.Node;

//from Code POV understand Object refrences in Java and how different or same it is with C++ pointers

public class LRUCache<K,V> {
    private static class Node<K,V>{
        private K key;
        private V value;
        Node<K,V> next, prev;
        Node(K key, V value){
            this.key = key; 
            this.value = value;
        }
    }

    private int capacity;
    private int size;
    HashMap<K, Node<K,V>> cache;
    Node<K,V> head;
    Node<K,V> foot;

    public LRUCache(int capacity){
        this.capacity = capacity;
        this.size = 0;
        head = new Node(-1, -1);
        foot = new Node(-1, -1);
        head.next = foot;
        foot.prev = head;
        cache = new HashMap<>();
    }

    public V get(K Key){
        if(cache.get(Key)==null){
            System.out.println("WTF");
            return null;
        }
        V value = cache.get(Key).value;
        Delete(cache.get(Key));
        Node<K,V> node = new Node<K,V>(Key, value);
        AddFront(node);
        cache.put(Key, node);
        return value;
    }

    public void put(K Key, V Value){
        if(cache.get(Key)!=null){
            //already exsisting node
            Delete(cache.get(Key));
        }
        else{
            //new node check size and delete LRU , last one n DLL if needed
            if(size == capacity){
                //delete LRU
                cache.remove(foot.prev.key);
                Delete(foot.prev);
                size--;
            }
             size++;
        }
        //add the new node in front
        Node<K,V> node = new Node<K,V>(Key, Value);
        AddFront(node);
       
        cache.put(Key, node);
    }


    private void AddFront(Node<K,V> node){
        Node<K,V> temp = head.next;
        head.next = node;
        node.prev = head;
        node.next = temp;
        temp.prev = node;
    }

    private void Delete(Node<K,V> node){
        Node<K,V> temp = node.prev;
        Node<K,V> temp2 = node.next;
        temp.next = temp2;
        temp2.prev = temp;
        node.next= null;
        node.prev = null;
    }



    public static void main(String[] args){
        LRUCache<Integer,Integer> cache =  new LRUCache<Integer, Integer>(2);

        cache.put(1,1);
        cache.put(2,2);
        System.out.println(cache.get(1));
        cache.put(3, 3);
        System.out.println( cache.get(2));
        cache.put(4, 4);
        System.out.println( cache.get(1));
        System.out.println( cache.get(3));
        System.out.println( cache.get(4));

}

}
