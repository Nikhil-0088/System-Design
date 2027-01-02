//certain capacity cache on which we can perform get and put
//whern the capacity is reached during a aPUT we deleted th least recebtly used key
//doubly Linked list for O(1) insertion and deltion time and track of recency 
// map with key--> node* for O(1) look up of a key node adress.

//from Code POV understand Object refrences in Java and how different or same it is with C++ pointers

public class LRUCache {
    private static class Node<K,V>{
        private K key;
        private V value;
        Node<K,V> next, prev;
        Node(K key, V Value){
            this.key = key; 
            this.value = value;
        }
    }

    public LRUCache(int capacity){
        
    }


    void AddFront(Node<K,V> node){

    }


    public static void main(String[] args){

}

}
