package ru.mirea.project.android.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import android.app.Application;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.model.RegisterRequest;
import ru.mirea.project.android.model.UserDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;

public final class RegisterViewModel extends AndroidViewModel {
    private final MutableLiveData<State> state = new MutableLiveData<>(State.idle());
    private Call<UserDto> activeCall;

    public RegisterViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<State> getState() {
        return state;
    }

    public void register(RegisterRequest request) {
        State current = state.getValue();
        if (current != null && current.status == Status.LOADING) {
            return;
        }

        state.setValue(State.loading());
        activeCall = ApiClient.getInstance(getApplication()).getApi().register(request);
        activeCall.enqueue(new Callback<UserDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<UserDto> call,
                    @NonNull Response<UserDto> response
            ) {
                if (response.isSuccessful() && response.body() != null) {
                    state.setValue(State.success());
                } else if (response.isSuccessful()) {
                    state.setValue(State.error("Сервер не подтвердил регистрацию."));
                } else {
                    state.setValue(State.error(NetworkErrorHandler.fromResponse(response).getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserDto> call, @NonNull Throwable throwable) {
                if (!call.isCanceled()) {
                    state.setValue(State.error(NetworkErrorHandler.fromException(throwable).getMessage()));
                }
            }
        });
    }

    @Override
    protected void onCleared() {
        if (activeCall != null) {
            activeCall.cancel();
        }
    }

    public enum Status {
        IDLE,
        LOADING,
        SUCCESS,
        ERROR
    }

    public static final class State {
        public final Status status;
        public final String message;

        private State(Status status, String message) {
            this.status = status;
            this.message = message;
        }

        private static State idle() {
            return new State(Status.IDLE, null);
        }

        private static State loading() {
            return new State(Status.LOADING, null);
        }

        private static State success() {
            return new State(Status.SUCCESS, null);
        }

        private static State error(String message) {
            return new State(Status.ERROR, message);
        }
    }
}
