package org.dr460nf1r3.dragoneye.core.notify

/** The apps on the phone that receive messages for UnifiedPush. One of them does it for all profiles. */
public interface PushDistributors {
    /** Empty if the user needs to install one. */
    public suspend fun installed(): List<PushDistributor>

    /**
     * Null until the user chooses one, also if there is only one. Each app can say that it is a distributor, and it
     * could then drop the messages and give the relay any address.
     */
    public suspend fun current(): PushDistributor?

    /** The next [PushRegistrar.sync] registers with it. */
    public suspend fun choose(distributor: PushDistributor)
}
