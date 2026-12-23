package com.xzymon.hiccup.user;

/** Kto wykonuje żądanie. Po dodaniu logowania zmieni się tylko implementacja. */
public interface CurrentUserProvider {

	int currentUserId();

}
