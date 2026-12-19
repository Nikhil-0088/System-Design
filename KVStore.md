https://systemdesignsimulator.org/designs/kv-store --> read again and understand things that were missed previously

**Question**
1. Design a always writable , hortizintally sclaaed Key value store with , tunable consistency: N replicas, configirauble W/R quourms, *vector-clock configuration, gossip membership, ant-entropy repair.

additional notes: used for any workload that reads and write snigle values by a primary key at massive scale.
eg: session stores, shopping cart, leaderboard., Nteflix used cassndra ( KV store) for streaming-session state.

**Requirments**
Functional 
1. PUT(key, value, context): context is the vector clock value, GET ( key): returns the valur along with the vector clock, Delete(key)

in the put call,the vetcor clokc is nothing but a version, for example a server firt get a key it gets a vectore clock ( that is version) with it and then does some work and calls a PUT on the same key with the version it got when it did a get, to tell the DB that it has builts this value on top of which version when it did a GET

If two clients read the same version and then write independently, the store can accept both writes and return both versions on a later GET. Those versions are called sibling

and the the client can resolve these siblings using some kind of merge fucntion, will not loose any update in this case.

Functional
2. Any write has to be persisted across N (number set when a store is being set up)replicas, these replicas will be on a consistent hashing ring(check chat system desig for details) and any Key will be written to N replicas on the ring on the clocl wise side.

Functional
3. Tunable consistency per operation: caller picks W (write quorum) and R (read quorum) 
quorum is min gurantee from the set N value to cinsider any read or wite a success,
example: lets say N=3 so any wrote will write a key to 3 replcas, and kets say write quorum, W =2 so for PUT ioperatiojn to succes , 2/3 nodes must send a ACK saying write was good and same for read qurom , R=2, if reads from 2/3 nodes match then that value is returned, 

for high availaility we can use sloppy quorum + hinted hand off, but it risks consistency gurantess
Example: Suppose K:V pair lives on 3 replicas say A, B, and C and lets say B and C go offline, and we have N=3 and W=2 and R=2 then With a strict quorum, a write that needs W=2 cannot succeed because only one of the three assigned replicas can acknowledge it.

Non functional
with a sloppy quorum, we will find any othe rvaailable node lets say D that is not a replic for this key, but for time bing we use it to store the write along with a hint saying "This copy is for B" on D. When B is reachable again, D sends it the write. After B acknowledges, D can clear the hint.

So sloppy quorum is the decision to use D for the write, and hinted handoff is how D delivers that write to B later.

the comnsistency trade off example:
lets say B and C come online and start serving get request before rececing the hinted hand off from D, with R=2 B and C will agree on a older value and reach the quorum and serve the request,
but the actual new value is on A and D and D is not considered as it is not a replica for this key.

4. Another non fucntion request is gossip, spreads information about which nodes are reachable amongst each other:
it is a de-centralised view, lets say A is not able to reach B it will keep the info thaty B is offline and same for when B comes back it removes that, maybe due to some wrong network configuration, A might say B is not reachable but C might say B is reachable , so each node will have its local state/copy. This info can be used for determining a fallback, during sloppy quorums.

Non Functional
5. Eventual Convergence within seconds via read repair + anti-entropy
when a disconnected replica joins back on the network, it might have missed few writes to its needs to get consistent with the other replica's, can happen in 2 ways:
i. read repair: when some one reads a key, lets say a helahty replica returned v1 and the replica needimng repair returnd v2, and vector clock of v1 is latest so we return v1 to the user and also send a backgriund signal for the replica to repair the value so it is consistent with others
ii. anti entropy means a schduled task that checks if a replica is bad and tries to fix it, ( this is for the keys to be repaired that are not read), it creates a Merkle tree between a helahty and catching up replica, The tree summarizes the keys and their stored versions with hashes.They compare the top hashes. If the hashes differ, they compare child hashes and drill down only into the sections that differ. At the differing sections, they compare individual records and exchange the versions each replica is missing.


**HLD**
1. Writes: Clients send a PUT request to a coordinator it computes the hash for the key and selectd N replicas from the consisten hasing ring, clockwise N replicas on the ring, and fans out the write request to all, waits for W( qrite quorum) number of replicas to ACK, in case any replica is down, it selects a fall back with a hint (sloppy quroumr + hint), that hint is used to catch up the replica that went down, once it is back up. on each replica Writes are purely Cassandra style: append to the commit log on the disk( WAL , for recovery playback), then write to teh memtable ( im memory) for faster lokk ups of recently added entries, once the mem table start filling up, these entries are moves to SSTable ( sorted string), we will have bloom filters ( in RAM) on top of SStables for read efficieny, that will confirms which SSTables to skip during read a key.

For optimal storage we wil do level compaction: meaning if a key is found in 2 SSTables, one has a older record of it and other has the newwest we will clean uyp the older record, and merge SSTables in the background.

2. Reads: Clients sends a GET call, coordinator find the corresponding replicas ( on the consistent hashing ring) of this key using the hash and then fans out the get request to all N replicaes of that Key, the follwing are the possibilities:
i. We get replies from R ( read quorum) number of replcas and all match , we return that value
ii. We get replies from R replicas and all do not matychm we send the latest vector clock output and send a read repair request to relicas that are lagging
iii. We get replies from R replicas and they return siblings ( different values, but same vector clock-->), we return all the the client and wait for what kind of merge stratergy to use ( reply from client) and then merge the siblings, in case the number of siblings> certain threshold( lets say 10 ), we will fall back to LWW ( latest write wins) merge straterhy and merge the siblings.

The other part of read is how each replica searches the key: search in memtable--> if not found search throughthe SSTables, skip the SSTables thgat blomm filters highlight fo sure not to find the value.

3. anti-entropy repair: a process with create Merkle tree between 2 replicas sharing different keys,

the merkle tree is generated biottom up, each node is a hash of key, value, vector clock 
and the parent node is a has combined of its 2 clid nodes, and so on...

during repair we read from top up: lets say root of the 2 tress of 2 replicas do not match, that means some key has a different value in these 2 replicas and needs to be repaired, so we check the chikls nodes, lests say left chils hash matches and it cover kesy randing from(1-50) so we are sure that in 2 replicas the values of keys ranging from 1-50 are same and we need to looks for keys above 50, an so on we can compre and pin oiut exact differences and send back to the other replicas for repair.